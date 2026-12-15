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

import jakarta.validation.Valid;
import java.util.UUID;

import com.iqkv.docintelligence.catalogservice.infrastructure.security.JwtClaimNames;
import com.iqkv.docintelligence.catalogservice.venue.dto.VenueDtos;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Tenant-facing venue surface — full CRUD over the tenant's own venue records.
 *
 * <p>Read endpoints ({@code GET}) and write endpoints ({@code POST}, {@code PUT}, {@code PATCH}
 * — including {@code /{id}/metadata}) require {@code MEMBER}, {@code TENANT_OWNER}, or
 * {@code ADMIN} authority, so any tenant member may create and update venues. {@code DELETE}
 * (single and bulk) is restricted to {@code TENANT_OWNER} or {@code ADMIN}.
 *
 * <p>Every response uses the safe projection: curation fields ({@code confidence}, {@code source}
 * and the raw {@code metadata} document) are not exposed. The optional {@code masterVenueId}
 * relation key is kept so the caller can see whether a venue is linked to a master catalog entry.
 *
 * <p>The tenant context is resolved for these paths by {@code TenantExtractionFilter} from the
 * {@code X-Tenant-ID} header or the JWT {@code tenant_id} claim, so the
 * {@code MyBatisSchemaInterceptor} routes queries to the member's own {@code t_{tenantKey}}
 * schema.
 */
@RestController
@RequestMapping("/api/v1/catalog/venues")
@Tag(name = "Venues", description = "Full CRUD over the tenant's own venue records")
@SecurityRequirement(name = "bearerAuth")
public class VenueRestResource {

  private final VenueService venueService;

  public VenueRestResource(final VenueService venueService) {
    this.venueService = venueService;
  }

  // ─── Read surface (MEMBER / TENANT_OWNER / ADMIN) ────────────────────────

  @GetMapping
  @PreAuthorize("hasAnyAuthority('MEMBER', 'TENANT_OWNER', 'ADMIN')")
  @Operation(
      summary = "Search tenant venues",
      description = "Keyword search over name, address and city, with an optional exact-city "
                    + "filter and offset pagination. Supports optional sort by name (asc/desc); "
                    + "omitting sortBy returns venues ordered by most recently added. "
                    + "Returns the safe projection only.")
  @Parameter(name = "X-Tenant-ID", in = ParameterIn.HEADER, required = false,
             description = "8-char alphanumeric tenant key. "
                           + "Can be omitted when the JWT carries a tenant_id claim.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Matching tenant venues",
                   content = @Content(schema = @Schema(implementation = VenueDtos.VenueListResponse.class))),
      @ApiResponse(responseCode = "400", description = "Tenant ID could not be resolved", content = @Content),
      @ApiResponse(responseCode = "401", description = "Missing or invalid JWT", content = @Content),
      @ApiResponse(responseCode = "403", description = "Access denied — MEMBER, TENANT_OWNER or ADMIN authority required", content = @Content)
  })
  public ResponseEntity<VenueDtos.VenueListResponse> search(
      @AuthenticationPrincipal final Jwt jwt,
      @Parameter(description = "Free-text keyword matched against name, address and city")
      @RequestParam(required = false) final String search,
      @Parameter(description = "Exact city filter, compared case-insensitively")
      @RequestParam(required = false) final String city,
      @Parameter(description = "Sort field: 'name' or omit for recently added (default)")
      @RequestParam(required = false) final String sortBy,
      @Parameter(description = "Sort direction: 'asc' (default when sortBy is set) or 'desc'")
      @RequestParam(required = false) final String sortDir,
      @Parameter(description = "Maximum number of venues to return")
      @RequestParam(defaultValue = "20") final int limit,
      @Parameter(description = "Zero-based row offset")
      @RequestParam(defaultValue = "0") final int offset) {
    final UUID userId = UUID.fromString(jwt.getClaimAsString(JwtClaimNames.USER_ID));
    return ResponseEntity.ok(venueService.searchPublicVenues(search, city, sortBy, sortDir, limit, offset, userId));
  }

  @GetMapping("/count")
  @PreAuthorize("hasAnyAuthority('MEMBER', 'TENANT_OWNER', 'ADMIN')")
  @Operation(
      summary = "Count tenant venues",
      description = "Returns the number of venues visible to the caller using a database-level "
                    + "COUNT query — no rows are loaded into memory. In a personal workspace the "
                    + "total covers the caller's own venues plus the ones shared with them; in an "
                    + "organization workspace it covers every venue in the schema.")
  @Parameter(name = "X-Tenant-ID", in = ParameterIn.HEADER, required = false,
             description = "8-char alphanumeric tenant key. "
                           + "Can be omitted when the JWT carries a tenant_id claim.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Venue count for the caller",
                   content = @Content(schema = @Schema(implementation = VenueDtos.VenueCountResponse.class))),
      @ApiResponse(responseCode = "400", description = "Tenant ID could not be resolved", content = @Content),
      @ApiResponse(responseCode = "401", description = "Missing or invalid JWT", content = @Content),
      @ApiResponse(responseCode = "403", description = "Access denied — MEMBER, TENANT_OWNER or ADMIN authority required", content = @Content)
  })
  public ResponseEntity<VenueDtos.VenueCountResponse> count(
      @AuthenticationPrincipal final Jwt jwt) {
    final UUID userId = UUID.fromString(jwt.getClaimAsString(JwtClaimNames.USER_ID));
    return ResponseEntity.ok(venueService.countPublicVenues(userId));
  }

  @GetMapping("/{id}")
  @PreAuthorize("hasAnyAuthority('MEMBER', 'TENANT_OWNER', 'ADMIN')")
  @Operation(
      summary = "Get a tenant venue",
      description = "Returns the safe projection of the given tenant venue. "
                    + "Responds 404 when the venue does not exist.")
  @Parameter(name = "X-Tenant-ID", in = ParameterIn.HEADER, required = false,
             description = "8-char alphanumeric tenant key. "
                           + "Can be omitted when the JWT carries a tenant_id claim.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Venue found",
                   content = @Content(schema = @Schema(implementation = VenueDtos.VenuePublicResponse.class))),
      @ApiResponse(responseCode = "400", description = "Tenant ID could not be resolved", content = @Content),
      @ApiResponse(responseCode = "401", description = "Missing or invalid JWT", content = @Content),
      @ApiResponse(responseCode = "403", description = "Access denied — MEMBER, TENANT_OWNER or ADMIN authority required", content = @Content),
      @ApiResponse(responseCode = "404", description = "Venue not found", content = @Content)
  })
  public ResponseEntity<VenueDtos.VenuePublicResponse> getById(
      @Parameter(description = "Venue UUID") @PathVariable final UUID id,
      @AuthenticationPrincipal final Jwt jwt) {
    final UUID userId = UUID.fromString(jwt.getClaimAsString(JwtClaimNames.USER_ID));
    return ResponseEntity.ok(venueService.getPublicVenue(id, userId));
  }

  @GetMapping("/search/semantic")
  @PreAuthorize("hasAnyAuthority('MEMBER', 'TENANT_OWNER', 'ADMIN')")
  @Operation(
      summary = "Semantic search over tenant venues",
      description = "Natural-language search: an AI query planner splits the query into hard "
                    + "filters (city, venue type, capacity, catering policy, amenities, "
                    + "accessibility) and a residual vector query, then ranks the tenant's venues "
                    + "by cosine similarity. Returns the safe projection of the ranked items plus "
                    + "the filters that were applied. Only venues with an embedding are considered.")
  @Parameter(name = "X-Tenant-ID", in = ParameterIn.HEADER, required = false,
             description = "8-char alphanumeric tenant key. "
                           + "Can be omitted when the JWT carries a tenant_id claim.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Ranked tenant venues",
                   content = @Content(schema = @Schema(implementation = VenueDtos.VenuePublicSemanticSearchResponse.class))),
      @ApiResponse(responseCode = "400", description = "Tenant ID could not be resolved", content = @Content),
      @ApiResponse(responseCode = "401", description = "Missing or invalid JWT", content = @Content),
      @ApiResponse(responseCode = "403", description = "Access denied — MEMBER, TENANT_OWNER or ADMIN authority required", content = @Content)
  })
  public ResponseEntity<VenueDtos.VenuePublicSemanticSearchResponse> semanticSearch(
      @AuthenticationPrincipal final Jwt jwt,
      @Parameter(description = "Natural-language search query")
      @RequestParam final String q,
      @Parameter(description = "Optional explicit city filter; overrides the city the planner derives")
      @RequestParam(required = false) final String city,
      @Parameter(description = "Maximum number of venues to return (capped at 100)")
      @RequestParam(defaultValue = "20") final int limit) {
    final int effectiveLimit = Math.min(limit, 100);
    final UUID userId = UUID.fromString(jwt.getClaimAsString(JwtClaimNames.USER_ID));
    return ResponseEntity.ok(venueService.semanticSearchPublic(q, city, effectiveLimit, userId));
  }

  // ─── Write surface (MEMBER / TENANT_OWNER / ADMIN; delete owner/admin only) ─

  @PostMapping
  @PreAuthorize("hasAnyAuthority('MEMBER', 'TENANT_OWNER', 'ADMIN')")
  @Operation(
      summary = "Create a tenant venue",
      description = "Creates a venue in the active tenant schema. Curation fields (metadata, "
                    + "confidence, source) are initialised to safe defaults and are not "
                    + "accepted in the request body. masterVenueId links the venue to a "
                    + "master catalog entry when provided. Returns 201 with the safe projection.")
  @Parameter(name = "X-Tenant-ID", in = ParameterIn.HEADER, required = false,
             description = "8-char alphanumeric tenant key. "
                           + "Can be omitted when the JWT carries a tenant_id claim.")
  @ApiResponses({
      @ApiResponse(responseCode = "201", description = "Venue created",
                   content = @Content(schema = @Schema(implementation = VenueDtos.VenuePublicResponse.class))),
      @ApiResponse(responseCode = "400", description = "Request validation failed or tenant ID unresolvable",
                   content = @Content),
      @ApiResponse(responseCode = "401", description = "Missing or invalid JWT", content = @Content),
      @ApiResponse(responseCode = "403",
                   description = "Access denied — MEMBER, TENANT_OWNER or ADMIN authority required", content = @Content)
  })
  public ResponseEntity<VenueDtos.VenuePublicResponse> create(
      @AuthenticationPrincipal final Jwt jwt,
      @Valid @RequestBody final VenueDtos.VenuePublicWriteRequest request) {
    final UUID userId = UUID.fromString(jwt.getClaimAsString(JwtClaimNames.USER_ID));
    final String planCode = jwt.getClaimAsString(JwtClaimNames.PLAN_CODE);
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(venueService.createPublicVenue(request, userId, planCode));
  }

  @PutMapping("/{id}")
  @PreAuthorize("hasAnyAuthority('MEMBER', 'TENANT_OWNER', 'ADMIN')")
  @Operation(
      summary = "Replace a tenant venue",
      description = "Full replace of the tenant-visible fields. Curation fields are not "
                    + "modified. Responds 404 when the venue does not exist.")
  @Parameter(name = "X-Tenant-ID", in = ParameterIn.HEADER, required = false,
             description = "8-char alphanumeric tenant key. "
                           + "Can be omitted when the JWT carries a tenant_id claim.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Venue replaced",
                   content = @Content(schema = @Schema(implementation = VenueDtos.VenuePublicResponse.class))),
      @ApiResponse(responseCode = "400", description = "Request validation failed or tenant ID unresolvable",
                   content = @Content),
      @ApiResponse(responseCode = "401", description = "Missing or invalid JWT", content = @Content),
      @ApiResponse(responseCode = "403",
                   description = "Access denied — MEMBER, TENANT_OWNER or ADMIN authority required", content = @Content),
      @ApiResponse(responseCode = "404", description = "Venue not found", content = @Content)
  })
  public ResponseEntity<VenueDtos.VenuePublicResponse> replace(
      @Parameter(description = "Venue UUID") @PathVariable final UUID id,
      @AuthenticationPrincipal final Jwt jwt,
      @Valid @RequestBody final VenueDtos.VenuePublicWriteRequest request) {
    final UUID userId = UUID.fromString(jwt.getClaimAsString(JwtClaimNames.USER_ID));
    return ResponseEntity.ok(venueService.replacePublicVenue(id, request, userId));
  }

  @PatchMapping("/{id}")
  @PreAuthorize("hasAnyAuthority('MEMBER', 'TENANT_OWNER', 'ADMIN')")
  @Operation(
      summary = "Partially update a tenant venue",
      description = "Only the fields present (non-null) in the request are overwritten. "
                    + "Curation fields are never modified. Responds 404 when the venue does not exist.")
  @Parameter(name = "X-Tenant-ID", in = ParameterIn.HEADER, required = false,
             description = "8-char alphanumeric tenant key. "
                           + "Can be omitted when the JWT carries a tenant_id claim.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Venue updated",
                   content = @Content(schema = @Schema(implementation = VenueDtos.VenuePublicResponse.class))),
      @ApiResponse(responseCode = "400", description = "Tenant ID could not be resolved", content = @Content),
      @ApiResponse(responseCode = "401", description = "Missing or invalid JWT", content = @Content),
      @ApiResponse(responseCode = "403",
                   description = "Access denied — MEMBER, TENANT_OWNER or ADMIN authority required", content = @Content),
      @ApiResponse(responseCode = "404", description = "Venue not found", content = @Content)
  })
  public ResponseEntity<VenueDtos.VenuePublicResponse> patch(
      @Parameter(description = "Venue UUID") @PathVariable final UUID id,
      @AuthenticationPrincipal final Jwt jwt,
      @RequestBody final VenueDtos.VenuePublicPatchRequest request) {
    final UUID userId = UUID.fromString(jwt.getClaimAsString(JwtClaimNames.USER_ID));
    return ResponseEntity.ok(venueService.patchPublicVenue(id, request, userId));
  }

  @DeleteMapping("/{id}")
  @PreAuthorize("hasAnyAuthority('TENANT_OWNER', 'ADMIN')")
  @Operation(
      summary = "Delete a tenant venue",
      description = "Permanently deletes the venue from the active tenant schema. "
                    + "Responds 404 when the venue does not exist.")
  @Parameter(name = "X-Tenant-ID", in = ParameterIn.HEADER, required = false,
             description = "8-char alphanumeric tenant key. "
                           + "Can be omitted when the JWT carries a tenant_id claim.")
  @ApiResponses({
      @ApiResponse(responseCode = "204", description = "Venue deleted", content = @Content),
      @ApiResponse(responseCode = "400", description = "Tenant ID could not be resolved", content = @Content),
      @ApiResponse(responseCode = "401", description = "Missing or invalid JWT", content = @Content),
      @ApiResponse(responseCode = "403",
                   description = "Access denied — TENANT_OWNER or ADMIN authority required", content = @Content),
      @ApiResponse(responseCode = "404", description = "Venue not found", content = @Content)
  })
  public ResponseEntity<Void> delete(
      @Parameter(description = "Venue UUID") @PathVariable final UUID id,
      @AuthenticationPrincipal final Jwt jwt) {
    final UUID userId = UUID.fromString(jwt.getClaimAsString(JwtClaimNames.USER_ID));
    venueService.deletePublicVenue(id, userId);
    return ResponseEntity.noContent().build();
  }

  @PatchMapping("/{id}/metadata")
  @PreAuthorize("hasAnyAuthority('MEMBER', 'TENANT_OWNER', 'ADMIN')")
  @Operation(
      summary = "Update tenant venue metadata",
      description = "Replaces the metadata document of the given venue. The request body must "
                    + "contain the full serialised MetadataDocument JSON — no delta merge is "
                    + "performed. All other venue fields (name, address, curation signals) are "
                    + "left untouched. Responds 404 when the venue does not exist.")
  @Parameter(name = "X-Tenant-ID", in = ParameterIn.HEADER, required = false,
             description = "8-char alphanumeric tenant key. "
                           + "Can be omitted when the JWT carries a tenant_id claim.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Metadata updated",
                   content = @Content(schema = @Schema(implementation = VenueDtos.VenuePublicResponse.class))),
      @ApiResponse(responseCode = "400", description = "Request validation failed or tenant ID unresolvable",
                   content = @Content),
      @ApiResponse(responseCode = "401", description = "Missing or invalid JWT", content = @Content),
      @ApiResponse(responseCode = "403",
                   description = "Access denied — MEMBER, TENANT_OWNER or ADMIN authority required", content = @Content),
      @ApiResponse(responseCode = "404", description = "Venue not found", content = @Content)
  })
  public ResponseEntity<VenueDtos.VenuePublicResponse> patchMetadata(
      @Parameter(description = "Venue UUID") @PathVariable final UUID id,
      @AuthenticationPrincipal final Jwt jwt,
      @Valid @RequestBody final VenueDtos.VenueMetadataPatchRequest request) {
    final UUID userId = UUID.fromString(jwt.getClaimAsString(JwtClaimNames.USER_ID));
    return ResponseEntity.ok(venueService.patchVenueMetadata(id, request.metadata(), userId));
  }

  @GetMapping("/{id}/metadata/{field}/history")
  @PreAuthorize("hasAnyAuthority('MEMBER', 'TENANT_OWNER', 'ADMIN')")
  @Operation(
      summary = "Get a metadata field's change history",
      description = "Returns the append-only provenance history of one metadata item field on the "
                    + "given venue, most recent change first. The metadata document is replaced "
                    + "whole, so each recorded change carries the field's value before and after, "
                    + "who made it and when. Responds 404 when the venue does not exist.")
  @Parameter(name = "X-Tenant-ID", in = ParameterIn.HEADER, required = false,
             description = "8-char alphanumeric tenant key. "
                           + "Can be omitted when the JWT carries a tenant_id claim.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Field change history",
                   content = @Content(schema = @Schema(implementation = VenueDtos.VenueMetadataChangeListResponse.class))),
      @ApiResponse(responseCode = "400", description = "Tenant ID could not be resolved", content = @Content),
      @ApiResponse(responseCode = "401", description = "Missing or invalid JWT", content = @Content),
      @ApiResponse(responseCode = "403", description = "Access denied — MEMBER, TENANT_OWNER or ADMIN authority required", content = @Content),
      @ApiResponse(responseCode = "404", description = "Venue not found", content = @Content)
  })
  public ResponseEntity<VenueDtos.VenueMetadataChangeListResponse> getMetadataFieldHistory(
      @Parameter(description = "Venue UUID") @PathVariable final UUID id,
      @Parameter(description = "Metadata item field, e.g. max_total") @PathVariable final String field,
      @AuthenticationPrincipal final Jwt jwt) {
    final UUID userId = UUID.fromString(jwt.getClaimAsString(JwtClaimNames.USER_ID));
    return ResponseEntity.ok(venueService.getMetadataFieldHistory(id, field, userId));
  }

  @GetMapping("/{id}/metadata-changes")
  @PreAuthorize("hasAnyAuthority('MEMBER', 'TENANT_OWNER', 'ADMIN')")
  @Operation(
      summary = "Get a venue's metadata change history",
      description = "Returns the append-only provenance history of the given venue across every "
                    + "metadata field, most recent change first. Paginated with limit/offset so a "
                    + "compact view can request only the latest few changes. Responds 404 when the "
                    + "venue does not exist.")
  @Parameter(name = "X-Tenant-ID", in = ParameterIn.HEADER, required = false,
             description = "8-char alphanumeric tenant key. "
                           + "Can be omitted when the JWT carries a tenant_id claim.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Venue change history",
                   content = @Content(schema = @Schema(implementation = VenueDtos.VenueMetadataChangeListResponse.class))),
      @ApiResponse(responseCode = "400", description = "Tenant ID could not be resolved", content = @Content),
      @ApiResponse(responseCode = "401", description = "Missing or invalid JWT", content = @Content),
      @ApiResponse(responseCode = "403", description = "Access denied — MEMBER, TENANT_OWNER or ADMIN authority required", content = @Content),
      @ApiResponse(responseCode = "404", description = "Venue not found", content = @Content)
  })
  public ResponseEntity<VenueDtos.VenueMetadataChangeListResponse> getMetadataChanges(
      @Parameter(description = "Venue UUID") @PathVariable final UUID id,
      @Parameter(description = "Maximum number of rows to return")
      @RequestParam(defaultValue = "20") final int limit,
      @Parameter(description = "Zero-based row offset")
      @RequestParam(defaultValue = "0") final int offset,
      @AuthenticationPrincipal final Jwt jwt) {
    final UUID userId = UUID.fromString(jwt.getClaimAsString(JwtClaimNames.USER_ID));
    final int effectiveLimit = Math.min(limit, 100);
    return ResponseEntity.ok(venueService.getMetadataChanges(id, effectiveLimit, offset, userId));
  }

  @DeleteMapping
  @PreAuthorize("hasAnyAuthority('TENANT_OWNER', 'ADMIN')")
  @Operation(
      summary = "Bulk delete tenant venues",
      description = "Permanently deletes every venue whose id appears in the request body, in a "
                    + "single request. Deletion is idempotent: ids that match no venue are "
                    + "silently ignored, so repeating the request is safe. The list is capped at "
                    + "100 ids. Responds 204 with no body.")
  @Parameter(name = "X-Tenant-ID", in = ParameterIn.HEADER, required = false,
             description = "8-char alphanumeric tenant key. "
                           + "Can be omitted when the JWT carries a tenant_id claim.")
  @ApiResponses({
      @ApiResponse(responseCode = "204", description = "Venues deleted", content = @Content),
      @ApiResponse(responseCode = "400",
                   description = "Request validation failed — the id list is empty or holds more than 100 ids",
                   content = @Content),
      @ApiResponse(responseCode = "401", description = "Missing or invalid JWT", content = @Content),
      @ApiResponse(responseCode = "403",
                   description = "Access denied — TENANT_OWNER or ADMIN authority required", content = @Content)
  })
  public ResponseEntity<Void> deleteBulk(
      @AuthenticationPrincipal final Jwt jwt,
      @Valid @RequestBody final VenueDtos.VenueBulkDeleteRequest request) {
    final UUID userId = UUID.fromString(jwt.getClaimAsString(JwtClaimNames.USER_ID));
    venueService.deletePublicVenues(request.ids(), userId);
    return ResponseEntity.noContent().build();
  }

  // ─── Share sub-resource ──────────────────────────────────────────────────

  @GetMapping("/{id}/shares")
  @PreAuthorize("hasAnyAuthority('MEMBER', 'TENANT_OWNER', 'ADMIN')")
  @Operation(
      summary = "List share grants on a venue",
      description = "Returns all users the venue has been shared with and their roles. "
                    + "Responds 404 when the venue does not exist.")
  @Parameter(name = "X-Tenant-ID", in = ParameterIn.HEADER, required = false,
             description = "8-char alphanumeric tenant key. "
                           + "Can be omitted when the JWT carries a tenant_id claim.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Share grants for the venue",
                   content = @Content(schema = @Schema(implementation = VenueDtos.VenueShareListResponse.class))),
      @ApiResponse(responseCode = "401", description = "Missing or invalid JWT", content = @Content),
      @ApiResponse(responseCode = "403", description = "Access denied", content = @Content),
      @ApiResponse(responseCode = "404", description = "Venue not found", content = @Content)
  })
  public ResponseEntity<VenueDtos.VenueShareListResponse> getShares(
      @Parameter(description = "Venue UUID") @PathVariable final UUID id,
      @AuthenticationPrincipal final Jwt jwt) {
    final UUID userId = UUID.fromString(jwt.getClaimAsString(JwtClaimNames.USER_ID));
    return ResponseEntity.ok(venueService.getShares(id, userId));
  }

  @PostMapping("/{id}/shares")
  @PreAuthorize("hasAnyAuthority('MEMBER', 'TENANT_OWNER', 'ADMIN')")
  @Operation(
      summary = "Share a venue with a user",
      description = "Grants the given user access to the venue with the specified role. "
                    + "Only the venue owner or an ADMIN grantee may call this. "
                    + "Role must be ADMIN or EDITOR. Responds 404 when the venue does not exist.")
  @Parameter(name = "X-Tenant-ID", in = ParameterIn.HEADER, required = false,
             description = "8-char alphanumeric tenant key. "
                           + "Can be omitted when the JWT carries a tenant_id claim.")
  @ApiResponses({
      @ApiResponse(responseCode = "201", description = "Share grant created",
                   content = @Content(schema = @Schema(implementation = VenueDtos.VenueShareResponse.class))),
      @ApiResponse(responseCode = "400", description = "Validation error", content = @Content),
      @ApiResponse(responseCode = "401", description = "Missing or invalid JWT", content = @Content),
      @ApiResponse(responseCode = "403", description = "Access denied — owner or ADMIN grantee required",
                   content = @Content),
      @ApiResponse(responseCode = "404", description = "Venue not found", content = @Content)
  })
  public ResponseEntity<VenueDtos.VenueShareResponse> addShare(
      @Parameter(description = "Venue UUID") @PathVariable final UUID id,
      @AuthenticationPrincipal final Jwt jwt,
      @Valid @RequestBody final VenueDtos.VenueShareRequest request) {
    final UUID userId = UUID.fromString(jwt.getClaimAsString(JwtClaimNames.USER_ID));
    return ResponseEntity.status(HttpStatus.CREATED).body(venueService.addShare(id, request, userId));
  }

  @PatchMapping("/{id}/shares/{userId}")
  @PreAuthorize("hasAnyAuthority('MEMBER', 'TENANT_OWNER', 'ADMIN')")
  @Operation(
      summary = "Update a share grant role",
      description = "Changes the role of an existing share grant. "
                    + "Only the venue owner or an ADMIN grantee may call this. "
                    + "Responds 404 when the venue or the grant does not exist.")
  @Parameter(name = "X-Tenant-ID", in = ParameterIn.HEADER, required = false,
             description = "8-char alphanumeric tenant key. "
                           + "Can be omitted when the JWT carries a tenant_id claim.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Share grant updated",
                   content = @Content(schema = @Schema(implementation = VenueDtos.VenueShareResponse.class))),
      @ApiResponse(responseCode = "400", description = "Validation error", content = @Content),
      @ApiResponse(responseCode = "401", description = "Missing or invalid JWT", content = @Content),
      @ApiResponse(responseCode = "403", description = "Access denied — owner or ADMIN grantee required",
                   content = @Content),
      @ApiResponse(responseCode = "404", description = "Venue or share grant not found", content = @Content)
  })
  public ResponseEntity<VenueDtos.VenueShareResponse> updateShareRole(
      @Parameter(description = "Venue UUID") @PathVariable final UUID id,
      @Parameter(description = "UUID of the user whose grant is being updated")
      @PathVariable final UUID userId,
      @AuthenticationPrincipal final Jwt jwt,
      @Valid @RequestBody final VenueDtos.VenueShareRequest request) {
    final UUID requestingUserId = UUID.fromString(jwt.getClaimAsString(JwtClaimNames.USER_ID));
    return ResponseEntity.ok(venueService.updateShareRole(id, userId, request.role(), requestingUserId));
  }

  @DeleteMapping("/{id}/shares/{userId}")
  @PreAuthorize("hasAnyAuthority('MEMBER', 'TENANT_OWNER', 'ADMIN')")
  @Operation(
      summary = "Revoke a share grant",
      description = "Removes the share grant for the given user on the given venue. "
                    + "Only the venue owner or an ADMIN grantee may call this. "
                    + "Responds 404 when the venue or the grant does not exist.")
  @Parameter(name = "X-Tenant-ID", in = ParameterIn.HEADER, required = false,
             description = "8-char alphanumeric tenant key. "
                           + "Can be omitted when the JWT carries a tenant_id claim.")
  @ApiResponses({
      @ApiResponse(responseCode = "204", description = "Share grant revoked", content = @Content),
      @ApiResponse(responseCode = "401", description = "Missing or invalid JWT", content = @Content),
      @ApiResponse(responseCode = "403", description = "Access denied — owner or ADMIN grantee required",
                   content = @Content),
      @ApiResponse(responseCode = "404", description = "Venue or share grant not found", content = @Content)
  })
  public ResponseEntity<Void> removeShare(
      @Parameter(description = "Venue UUID") @PathVariable final UUID id,
      @Parameter(description = "UUID of the user whose grant is being revoked")
      @PathVariable final UUID userId,
      @AuthenticationPrincipal final Jwt jwt) {
    final UUID requestingUserId = UUID.fromString(jwt.getClaimAsString(JwtClaimNames.USER_ID));
    venueService.removeShare(id, userId, requestingUserId);
    return ResponseEntity.noContent().build();
  }
}
