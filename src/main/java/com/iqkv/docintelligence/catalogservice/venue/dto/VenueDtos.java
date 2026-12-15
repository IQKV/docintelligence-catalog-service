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

package com.iqkv.docintelligence.catalogservice.venue.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Request and response records for the platform-admin tenant venue surface, grouped in one
 * place per the project convention. Write records carry bean-validation annotations; read
 * records are plain projections.
 */
public final class VenueDtos {

  private VenueDtos() {
  }

  /**
   * Full admin view of a tenant venue, including the optional {@code masterVenueId} relation key.
   */
  public record VenueResponse(
      UUID id,
      String name,
      String description,
      String address,
      String city,
      BigDecimal locationLat,
      BigDecimal locationLng,
      String metadata,
      BigDecimal confidence,
      String source,
      UUID masterVenueId,
      UUID createdBy,
      String visibility,
      Instant createdAt,
      Instant updatedAt) {
  }

  /**
   * List item — a narrower projection than {@link VenueResponse}, plus the denormalised
   * {@code primaryPhotoUrl} so list and thumbnail views can render the venue photo.
   */
  public record VenueSummaryView(
      UUID id,
      String name,
      String city,
      BigDecimal locationLat,
      BigDecimal locationLng,
      String primaryPhotoUrl,
      UUID masterVenueId,
      Instant createdAt,
      Instant updatedAt) {
  }

  /**
   * Admin search result page.
   *
   * @param items         the page of venues, ordered by the requested sort
   * @param totalElements total number of venues matching the same filters
   */
  public record VenueListResponse(List<VenueSummaryView> items, long totalElements) {
  }

  /**
   * Number of venues visible to the caller in the active tenant workspace, computed by a
   * {@code COUNT(*)} query. In a personal workspace this is the caller's own venues plus the
   * ones shared with them; in an organization workspace it is every venue in the schema.
   */
  public record VenueCountResponse(long total) {
  }

  /**
   * Write payload for both {@code POST /} (create) and {@code PUT /{id}} (full replace).
   *
   * <p>{@code metadata} and {@code confidence} are optional: a create falls back to the canonical
   * empty metadata document and full confidence. {@code masterVenueId} is optional — the tenant
   * venue is not linked to a master record when it is {@code null}. {@code visibility} defaults to
   * {@link com.iqkv.docintelligence.venue.Venue#VISIBILITY_PUBLIC} when {@code null}.
   */
  public record VenueWriteRequest(
      @NotBlank String name,
      String description,
      String address,
      String city,
      BigDecimal locationLat,
      BigDecimal locationLng,
      String metadata,
      BigDecimal confidence,
      @NotBlank String source,
      UUID masterVenueId,
      String visibility) {
  }

  /**
   * Partial update payload. A {@code null} field means "leave unchanged"; there is no way to
   * clear a field with this request, which is the documented limitation of a merge-style PATCH.
   * In particular {@code masterVenueId} can be set but not cleared to {@code null} via PATCH.
   */
  public record VenuePatchRequest(
      String name,
      String description,
      String address,
      String city,
      BigDecimal locationLat,
      BigDecimal locationLng,
      String metadata,
      BigDecimal confidence,
      String source,
      UUID masterVenueId,
      String visibility) {
  }

  /**
   * Tenant write payload for {@code POST /api/v1/catalog/venues} (create) and
   * {@code PUT /api/v1/catalog/venues/{id}} (full replace). Carries only the fields a tenant may
   * manage — curation fields ({@code metadata}, {@code confidence}, {@code source}) are not
   * accepted; the service applies ingestion defaults on create and leaves them untouched on
   * replace. {@code visibility} defaults to the context-appropriate value when {@code null}:
   * {@link com.iqkv.docintelligence.venue.Venue#VISIBILITY_PUBLIC} for org tenants,
   * {@link com.iqkv.docintelligence.venue.Venue#VISIBILITY_PRIVATE} for personal workspaces.
   */
  public record VenuePublicWriteRequest(
      @NotBlank String name,
      String description,
      String address,
      String city,
      BigDecimal locationLat,
      BigDecimal locationLng,
      UUID masterVenueId,
      String visibility) {
  }

  /**
   * Tenant metadata-only patch payload. Replaces the {@code metadata} string of the venue with
   * the caller-supplied value. All other fields (name, address, curation signals) are left
   * untouched. The value is the full serialised {@code MetadataDocument} JSON — the client
   * always sends the entire document, never a delta.
   */
  public record VenueMetadataPatchRequest(
      @NotBlank String metadata) {
  }

  /**
   * Tenant partial-update payload. A {@code null} field means "leave unchanged"; there is no
   * way to clear a field with this request, which is the documented limitation of a merge-style
   * PATCH. In particular {@code masterVenueId} can be set but not cleared to {@code null} via
   * PATCH.
   */
  public record VenuePublicPatchRequest(
      String name,
      String description,
      String address,
      String city,
      BigDecimal locationLat,
      BigDecimal locationLng,
      UUID masterVenueId,
      String visibility) {
  }

  /**
   * Tenant-facing view of a single venue — the safe projection. Hard curation signals
   * ({@code confidence}, {@code source}) are not exposed; {@code metadata} is included so
   * tenants can read and edit their own venue metadata document via the structured editor.
   * The optional {@code masterVenueId} relation key is kept so a member can see whether the
   * venue is linked to a master catalog entry, and the denormalised {@code primaryPhotoUrl}
   * lets a caller render a thumbnail without loading the asset list. {@code visibility} is
   * exposed so the owner can see and manage the sharing state of their venue.
   */
  public record VenuePublicResponse(
      UUID id,
      String name,
      String description,
      String address,
      String city,
      BigDecimal locationLat,
      BigDecimal locationLng,
      String primaryPhotoUrl,
      String metadata,
      UUID masterVenueId,
      String visibility,
      Instant createdAt,
      Instant updatedAt) {
  }

  /**
   * Request body for the tenant bulk-delete endpoint — a capped list of venue ids. The delete
   * is idempotent: ids that match no venue are silently ignored, so a repeated request is
   * always safe.
   */
  public record VenueBulkDeleteRequest(
      @NotEmpty @Size(max = 100) List<UUID> ids) {
  }

  /**
   * Single item in a tenant venue semantic search result page.
   *
   * <p>Carries the full admin projection plus a {@code similarity} score in the range
   * [0, 1] (1 = identical), derived from {@code 1 - cosine_distance}.
   */
  public record VenueSemanticSearchResult(
      UUID id,
      String name,
      String address,
      String city,
      BigDecimal locationLat,
      BigDecimal locationLng,
      String primaryPhotoUrl,
      String metadata,
      BigDecimal confidence,
      String source,
      UUID masterVenueId,
      Instant createdAt,
      Instant updatedAt,
      double similarity) {
  }

  /**
   * Tenant-facing semantic search item — the safe projection plus a {@code similarity} score in
   * the range [0, 1] (1 = identical). Curation fields ({@code metadata}, {@code confidence},
   * {@code source}) are not exposed; the denormalised {@code primaryPhotoUrl} lets a caller render
   * a thumbnail without loading the asset list.
   */
  public record VenuePublicSemanticSearchResult(
      UUID id,
      String name,
      String address,
      String city,
      BigDecimal locationLat,
      BigDecimal locationLng,
      String primaryPhotoUrl,
      UUID masterVenueId,
      Instant createdAt,
      Instant updatedAt,
      double similarity) {
  }

  /**
   * Hard filters the AI query planner derived from a semantic search query and applied to the
   * candidate set. Echoed back so a caller can see why the results were narrowed;
   * {@code null} or an empty collection means the filter was not applied.
   */
  public record VenueSemanticSearchFilters(
      String city,
      List<String> venueTypes,
      Integer minCapacity,
      Integer maxCapacity,
      String cateringPolicy,
      List<String> amenities,
      Boolean accessible) {
  }

  /**
   * Semantic search result page.
   *
   * @param items          ranked by similarity descending
   * @param totalElements  total number of embedded venues matching the same hard filters
   * @param appliedFilters filters the query planner applied, or an all-null filter set when none
   */
  public record VenueSemanticSearchResponse(List<VenueSemanticSearchResult> items, long totalElements,
                                            VenueSemanticSearchFilters appliedFilters) {
  }

  /**
   * Tenant-facing semantic search result page — the safe projection of the same ranking.
   *
   * @param items          ranked by similarity descending
   * @param totalElements  total number of embedded venues matching the same hard filters
   * @param appliedFilters filters the query planner applied, or an all-null filter set when none
   */
  public record VenuePublicSemanticSearchResponse(List<VenuePublicSemanticSearchResult> items,
                                                  long totalElements,
                                                  VenueSemanticSearchFilters appliedFilters) {
  }

  // ─── Field extraction (fill-from-source) ──────────────────────────────────

  /**
   * One AI-suggested metadata field patch — mirrors the front-end VenueEnrichmentSuggestion.
   * Used by the {@code /enrichment/apply} endpoint to merge accepted suggestions into the
   * venue's metadata document.
   */
  public record VenueEnrichmentSuggestion(
      @NotBlank String group,
      @NotBlank String field,
      @NotBlank String value) {
  }

  /**
   * Request body for the apply endpoint — a list of accepted field patches to merge into the
   * venue metadata document.
   */
  public record VenueEnrichmentApplyRequest(
      @NotEmpty List<VenueEnrichmentSuggestion> patches) {
  }

  /**
   * Request body for the single-field extraction endpoint.
   *
   * <p>The tenant picks one concrete {@code metadata.items} row ({@code group}/{@code field}) and
   * one preloaded source document ({@code sourceTextId}) — the raw text extracted from the venue's
   * PDF. The assistant finds the matching value inside that text and returns it verbatim; there is
   * no free-form chat and no field list, because the venue metadata schema is strictly predefined.
   *
   * <p>{@code fieldLabel}, {@code valueType} and {@code allowedValues} come from the front-end
   * metadata spec and constrain the extraction: enumerated fields must resolve to one of the
   * allowed values, numeric fields to a number. {@code currentValue} is the value currently stored
   * in the row, when any, so the model can judge whether the source refines it.
   */
  public record VenueFieldExtractionRequest(
      @NotBlank String group,
      @NotBlank String field,
      String fieldLabel,
      String valueType,
      List<String> allowedValues,
      UUID sourceTextId,
      String currentValue) {
  }

  /**
   * A single-field extraction result.
   *
   * <p>{@code found} is {@code false} when the source text carries no value for the field, when the
   * chosen source does not belong to the venue, or when the AI feature is disabled / the model is
   * unreachable — the endpoint never errors on those, it degrades to {@code found=false}. {@code
   * evidence} is the verbatim excerpt from the source the value was taken from, so the tenant can
   * verify the match before applying it.
   */
  public record VenueFieldExtractionResponse(
      String group,
      String field,
      String value,
      String evidence,
      boolean found) {
  }

  // ─── Sharing ──────────────────────────────────────────────────────────────

  /**
   * Request body for granting or updating a venue share. {@code role} must be one of
   * {@link com.iqkv.docintelligence.venue.VenueShare#ROLE_ADMIN} or
   * {@link com.iqkv.docintelligence.venue.VenueShare#ROLE_EDITOR}.
   */
  public record VenueShareRequest(
      @NotNull UUID sharedWithUserId,
      @NotBlank String role) {
  }

  /**
   * View of one {@code venue_shares} row returned to the caller.
   */
  public record VenueShareResponse(
      UUID id,
      UUID venueId,
      UUID sharedWithUserId,
      String role,
      UUID grantedBy,
      java.time.Instant createdAt) {
  }

  /**
   * All share grants on one venue.
   */
  public record VenueShareListResponse(List<VenueShareResponse> items) {
  }

  // ─── Metadata change history ──────────────────────────────────────────────

  /**
   * One entry of a metadata field's append-only change history — a row of
   * {@code venue_metadata_changes}. The metadata document is replaced whole, so each entry
   * records the field's value before and after the edit, who made it and when.
   *
   * <p>{@code oldValue} and {@code newValue} are the raw JSON of the field's value, kept as
   * strings like the metadata document itself; {@code oldValue} is {@code null} on the first set
   * and {@code newValue} is {@code null} when the field is cleared. {@code changeSource} is one
   * of {@code MANUAL}, {@code ENRICHMENT} or {@code IMPORT}.
   */
  public record VenueMetadataChangeResponse(
      UUID id,
      UUID venueId,
      String fieldGroup,
      String fieldName,
      String oldValue,
      String newValue,
      String changeSource,
      UUID createdBy,
      Instant createdAt) {
  }

  /**
   * Full change history of one metadata field on one venue, most recent change first.
   */
  public record VenueMetadataChangeListResponse(List<VenueMetadataChangeResponse> items) {
  }
}
