/*
 * Copyright 2026 iQKV Foundation Team.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.iqkv.docintelligence.catalogservice.venue;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.iqkv.docintelligence.catalogservice.infrastructure.security.TenantKeys;
import com.iqkv.docintelligence.catalogservice.venue.dto.VenueDtos;
import com.iqkv.foundation.mybatis.util.PgVectorTypeHandler;
import com.iqkv.foundation.tenancy.TenantContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * Semantic (vector) search over the tenant venues, mirroring
 * {@code MasterVenueSemanticSearchService} for the tenant-scoped {@code venues} table.
 *
 * <p>The incoming query is first handed to {@link VenueQueryPlanner}, which asks the chat model
 * to split it into hard filters (city, venue type, capacity, catering policy, amenities,
 * accessibility) and a residual free-text query. The hard filters become JSONB {@code WHERE}
 * predicates that narrow the candidate set, and only the residual text is embedded — so a long,
 * multi-constraint query no longer dilutes the vector match. Only venues already carrying an
 * embedding are considered; the planner disabled or unreachable degrades to embedding the raw
 * query with no hard filters.
 *
 * <p>Unlike the master catalog (a single {@code public.master_venue} table), tenant venues live in
 * a {@code t_{tenantKey}} schema. The query is schema-qualified with the active tenant key read
 * from {@link TenantContext} and validated against the same identifier rule the
 * {@code MyBatisSchemaInterceptor} enforces, so the pgvector {@code <=>} operator resolves the
 * per-tenant HNSW index. The controller sets the tenant context from the {@code {tenantKey}}
 * path variable before this service runs.
 */
@Service
class VenueSemanticSearchService {

  private static final Logger log = LoggerFactory.getLogger(VenueSemanticSearchService.class);

  /**
   * Identifier rule shared with {@code MyBatisSchemaInterceptor}; the tenant key is interpolated.
   */
  private static final java.util.regex.Pattern SAFE_TENANT_KEY =
      java.util.regex.Pattern.compile("^[a-zA-Z0-9_]+$");

  private static final String SEARCH_SELECT = """
      SELECT id, name, address, city, location_lat, location_lng,
             metadata, confidence, source, master_venue_id,
             created_at, updated_at,
             1 - (embedding <=> ?::vector) AS similarity
      FROM %s
      WHERE embedding IS NOT NULL
      """;

  private static final String SEARCH_ORDER = "\nORDER BY embedding <=> ?::vector\nLIMIT ?";

  /**
   * Extracts {@code capacity.max_total} from the flat metadata item list as a number. The item
   * list stores {@code value} with its native JSON type, so the text guard yields SQL {@code NULL}
   * for anything that is not a positive number; the {@code >=} comparison then treats it as
   * "no match" instead of aborting the whole query on a malformed value. The key is absent on rows
   * whose metadata is the bare {@code {"_schema_version":1}} default, which leaves the subquery
   * {@code NULL} and excludes them.
   */
  private static final String CAPACITY_NUMERIC =
      "(SELECT CASE WHEN item->>'value' ~ '^[0-9]+(\\.[0-9]+)?$' "
      + "THEN (item->>'value')::numeric END "
      + "FROM jsonb_array_elements(metadata->'items') AS item "
      + "WHERE item->>'group' = 'capacity' AND item->>'field' = 'max_total' LIMIT 1)";

  private final JdbcTemplate jdbcTemplate;

  private final EmbeddingModel embeddingModel;

  private final VenueQueryPlanner queryPlanner;

  private final VenueAssetService venueAssetService;

  VenueSemanticSearchService(final JdbcTemplate jdbcTemplate,
                             final EmbeddingModel embeddingModel,
                             final VenueQueryPlanner queryPlanner,
                             final VenueAssetService venueAssetService) {
    this.jdbcTemplate = jdbcTemplate;
    this.embeddingModel = embeddingModel;
    this.queryPlanner = queryPlanner;
    this.venueAssetService = venueAssetService;
  }

  /**
   * Runs a semantic search for {@code query} and returns up to {@code limit} results
   * ranked by cosine similarity descending, without any per-user row scoping.
   *
   * @param query natural-language search query
   * @param city  optional explicit city filter; takes precedence over the city the planner
   *              extracts; {@code null} leaves the decision to the planner
   * @param limit maximum number of results to return
   * @return search response with ranked items, a total count of matching venues, and the hard
   *         filters that were applied
   */
  public VenueDtos.VenueSemanticSearchResponse search(final String query,
                                                      final String city,
                                                      final int limit) {
    return search(query, city, limit, null);
  }

  /**
   * Runs a semantic search for {@code query} and returns up to {@code limit} results
   * ranked by cosine similarity descending.
   *
   * <p>In a personal workspace the candidates are narrowed to the venues the caller owns or holds a
   * share grant on, so a user never sees another user's personal venue in the vector results. In an
   * organization workspace the caller's tenant schema already isolates the data, so no row scope is
   * applied.
   *
   * @param query  natural-language search query
   * @param city   optional explicit city filter; takes precedence over the city the planner
   *               extracts; {@code null} leaves the decision to the planner
   * @param limit  maximum number of results to return
   * @param userId the calling user, used for the personal-workspace row scope; {@code null}
   *               disables the scope
   * @return search response with ranked items, a total count of matching venues, and the hard
   *         filters that were applied
   */
  public VenueDtos.VenueSemanticSearchResponse search(final String query,
                                                      final String city,
                                                      final int limit,
                                                      final UUID userId) {
    log.info("Semantic search started: query='{}', city={}, limit={}", query, city, limit);
    final VenueQueryPlanner.QueryPlan plan = queryPlanner.plan(query);
    final String effectiveCity = city != null ? city : plan.city();
    final Boolean accessible = Boolean.TRUE.equals(plan.accessible()) ? Boolean.TRUE : null;
    final Filter filter = buildFilter(effectiveCity, plan.venueTypes(), plan.minCapacity(),
        plan.maxCapacity(), plan.cateringPolicy(), plan.amenities(), accessible);

    log.info("Query plan resolved: city={}, venueTypes={}, capacity=[{}, {}], cateringPolicy={}, "
             + "amenities={}, accessible={}, residualQuery='{}'",
        effectiveCity, plan.venueTypes(), plan.minCapacity(), plan.maxCapacity(),
        plan.cateringPolicy(), plan.amenities(), accessible, plan.semanticQuery());

    final float[] embedding = embeddingModel.embed(plan.semanticQuery());
    final String vectorLiteral = PgVectorTypeHandler.toVectorLiteral(embedding);
    log.info("Embedded the residual query into a {}-dimensional vector", embedding.length);
    if (filter.sql().isEmpty()) {
      log.info("No hard filters resolved — every embedded venue is ranked by cosine similarity");
    } else {
      log.info("Applying hard-filter predicates:{}", filter.sql());
    }

    final String venuesTable = tenantVenuesTable();
    // JdbcTemplate bypasses MyBatisSchemaInterceptor, so the search_path is not set here — the row
    // scope must qualify venue_shares with the active tenant schema explicitly.
    final Filter scope = TenantKeys.isPersonalWorkspace() && userId != null
        ? personalScopeFilter(tenantSchema(), userId)
        : new Filter("", List.of());
    final String searchSelect = SEARCH_SELECT.formatted(venuesTable);
    final String countSelect = "SELECT COUNT(*) FROM " + venuesTable + " WHERE embedding IS NOT NULL";

    final List<Binder> binders = new ArrayList<>();
    binders.add((ps, index) -> ps.setObject(index, vectorLiteral, Types.OTHER)); // similarity projection
    binders.addAll(filter.binders());
    binders.addAll(scope.binders());
    binders.add((ps, index) -> ps.setObject(index, vectorLiteral, Types.OTHER)); // ORDER BY distance
    binders.add((ps, index) -> ps.setInt(index, limit));

    final List<Binder> countBinders = new ArrayList<>(filter.binders());
    countBinders.addAll(scope.binders());

    final List<VenueDtos.VenueSemanticSearchResult> items = jdbcTemplate.query(
        searchSelect + filter.sql() + scope.sql() + SEARCH_ORDER,
        ps -> bindAll(ps, binders),
        (rs, rowNum) -> {
          final UUID id = UUID.fromString(rs.getString("id"));
          final String masterVenueId = rs.getString("master_venue_id");
          return new VenueDtos.VenueSemanticSearchResult(
              id,
              rs.getString("name"),
              rs.getString("address"),
              rs.getString("city"),
              rs.getBigDecimal("location_lat"),
              rs.getBigDecimal("location_lng"),
              venueAssetService.resolvePrimaryPhotoUrl(id),
              rs.getString("metadata"),
              rs.getBigDecimal("confidence"),
              rs.getString("source"),
              masterVenueId == null ? null : UUID.fromString(masterVenueId),
              toInstant(rs.getTimestamp("created_at")),
              toInstant(rs.getTimestamp("updated_at")),
              rs.getDouble("similarity"));
        }
    );

    final List<Long> counts = jdbcTemplate.query(
        countSelect + filter.sql() + scope.sql(),
        ps -> bindAll(ps, countBinders),
        (rs, rowNum) -> rs.getLong(1));

    final VenueDtos.VenueSemanticSearchFilters appliedFilters = new VenueDtos.VenueSemanticSearchFilters(
        effectiveCity, plan.venueTypes(), plan.minCapacity(), plan.maxCapacity(),
        plan.cateringPolicy(), plan.amenities(), accessible);

    final long totalElements = counts.isEmpty() ? 0L : counts.get(0);
    log.info("Semantic search finished: {} item(s) returned out of {} venue(s) matching the filters",
        items.size(), totalElements);

    return new VenueDtos.VenueSemanticSearchResponse(items, totalElements, appliedFilters);
  }

  // ── Filter construction ───────────────────────────────────────────────────

  /**
   * Builds tenant search predicates from validated planner filters.
   *
   * @param city           optional city
   * @param venueTypes     canonical venue categories
   * @param minCapacity    optional lower capacity bound
   * @param maxCapacity    optional upper capacity bound
   * @param cateringPolicy optional catering policy
   * @param amenities      required amenities
   * @param accessible     whether accessible venues are required
   * @return parameterized SQL and binders
   */
  static Filter buildFilter(final String city,
                            final List<String> venueTypes,
                            final Integer minCapacity,
                            final Integer maxCapacity,
                            final String cateringPolicy,
                            final List<String> amenities,
                            final Boolean accessible) {
    final StringBuilder sql = new StringBuilder();
    final List<Binder> binders = new ArrayList<>();

    if (city != null) {
      sql.append("\n  AND LOWER(city) = LOWER(?)");
      binders.add((ps, index) -> ps.setObject(index, city, Types.VARCHAR));
    }
    addVenueTypeFilter(sql, binders, venueTypes);
    if (minCapacity != null) {
      sql.append("\n  AND ").append(CAPACITY_NUMERIC).append(" >= ?");
      binders.add((ps, index) -> ps.setObject(index, minCapacity, Types.NUMERIC));
    }
    if (maxCapacity != null) {
      sql.append("\n  AND ").append(CAPACITY_NUMERIC).append(" <= ?");
      binders.add((ps, index) -> ps.setObject(index, maxCapacity, Types.NUMERIC));
    }
    if (cateringPolicy != null) {
      addItemFilter(sql, binders, "catering", "policy", List.of(cateringPolicy));
    }
    addItemFilter(sql, binders, "amenities", "amenities", amenities);
    if (Boolean.TRUE.equals(accessible)) {
      // The flag is stored as a native JSON boolean, so it is matched as one.
      sql.append("\n  AND metadata->'items' @> ")
          .append("'[{\"group\":\"accessibility\",\"field\":\"ada_compliant\",\"value\":true}]'::jsonb");
    }
    return new Filter(sql.toString(), List.copyOf(binders));
  }

  /**
   * Adds an "any of these items" predicate over the flat metadata list. Each candidate value
   * becomes {@code metadata->'items' @> [{"group": g, "field": f, "value": v}]}; containment is
   * used so the {@code jsonb_ops} GIN index on {@code metadata->'items'} can back the filter. The
   * array is built in SQL via {@code jsonb_build_object} rather than by interpolating the value,
   * so a value containing quotes stays safe.
   */
  private static void addItemFilter(final StringBuilder sql,
                                    final List<Binder> binders,
                                    final String group,
                                    final String field,
                                    final List<String> values) {
    if (values == null || values.isEmpty()) {
      return;
    }
    sql.append("\n  AND (");
    for (int i = 0; i < values.size(); i++) {
      if (i > 0) {
        sql.append(" OR ");
      }
      sql.append("metadata->'items' @> jsonb_build_array(jsonb_build_object(")
          .append("'group', '").append(group)
          .append("', 'field', '").append(field)
          .append("', 'value', ?))");
      final String value = values.get(i);
      binders.add((ps, index) -> ps.setObject(index, value, Types.VARCHAR));
    }
    sql.append(")");
  }

  /**
   * Matches profile categories plus legacy scalar and array venue-type rows during the rollout.
   */
  private static void addVenueTypeFilter(final StringBuilder sql,
                                         final List<Binder> binders,
                                         final List<String> values) {
    if (values == null || values.isEmpty()) {
      return;
    }
    sql.append("\n  AND (");
    boolean first = true;
    for (final String value : values) {
      appendMetadataValueMatch(sql, binders, "profile", "category", value, first, false);
      first = false;
      appendMetadataValueMatch(sql, binders, "venue_type", "venue_type", value, first, false);
      appendMetadataValueMatch(sql, binders, "venue_type", "venue_type", value, false, true);
    }
    sql.append(")");
  }

  private static void appendMetadataValueMatch(final StringBuilder sql,
                                               final List<Binder> binders,
                                               final String group,
                                               final String field,
                                               final String value,
                                               final boolean first,
                                               final boolean arrayValue) {
    if (!first) {
      sql.append(" OR ");
    }
    sql.append("metadata->'items' @> jsonb_build_array(jsonb_build_object(")
        .append("'group', '").append(group)
        .append("', 'field', '").append(field)
        .append("', 'value', ");
    if (arrayValue) {
      sql.append("jsonb_build_array(?)");
    } else {
      sql.append("?");
    }
    sql.append("))");
    binders.add((ps, index) -> ps.setObject(index, value, Types.VARCHAR));
  }

  private static void bindAll(final PreparedStatement ps, final List<Binder> binders) throws SQLException {
    int index = 1;
    for (final Binder binder : binders) {
      binder.bind(ps, index++);
    }
  }

  private static java.time.Instant toInstant(final Timestamp ts) {
    return ts != null ? ts.toInstant() : null;
  }

  private String tenantSchema() {
    final String tenantKey = TenantContext.getCurrentTenant();
    if (tenantKey == null || !SAFE_TENANT_KEY.matcher(tenantKey).matches()) {
      throw new IllegalStateException("No valid tenant context for venue semantic search");
    }
    return "t_" + tenantKey;
  }

  private String tenantVenuesTable() {
    return tenantSchema() + ".venues";
  }

  /**
   * The personal-workspace row scope: the caller's own venues plus the ones shared with them. The
   * {@code venue_shares} table is schema-qualified because JdbcTemplate does not set the tenant
   * {@code search_path}.
   */
  private static Filter personalScopeFilter(final String schema, final UUID userId) {
    final String sql = "\n  AND (created_by = ? OR EXISTS ("
                       + "SELECT 1 FROM " + schema + ".venue_shares"
                       + " WHERE venue_id = venues.id AND shared_with_user_id = ?))";
    return new Filter(sql, List.of(
        (ps, index) -> ps.setObject(index, userId, Types.OTHER),
        (ps, index) -> ps.setObject(index, userId, Types.OTHER)));
  }

  /**
   * A parameterised SQL fragment and the binders that populate its placeholders, in order.
   */
  record Filter(String sql, List<Binder> binders) {
  }

  /**
   * Sets one positional parameter; kept as a named type so a {@link SQLException} can propagate.
   */
  @FunctionalInterface
  interface Binder {

    void bind(PreparedStatement ps, int index) throws SQLException;
  }
}
