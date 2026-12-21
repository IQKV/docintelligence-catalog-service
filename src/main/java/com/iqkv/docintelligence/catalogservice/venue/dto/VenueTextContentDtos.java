package com.iqkv.docintelligence.catalogservice.venue.dto;

import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Request and response records for the venue text-content surface, grouped in one place per the
 * project convention. Write records carry bean-validation annotations; read records are plain
 * projections.
 */
public final class VenueTextContentDtos {

  private VenueTextContentDtos() {
  }

  /**
   * Full view of one venue text-content row.
   */
  public record VenueTextContentResponse(
      UUID id,
      UUID venueId,
      UUID sourceAssetId,
      String label,
      String content,
      Instant createdAt,
      Instant updatedAt) {
  }

  /**
   * Page of text-content rows.
   *
   * @param items         the page of rows, ordered by {@code created_at} descending
   * @param totalElements total number of rows matching the same filters
   */
  public record VenueTextContentListResponse(List<VenueTextContentResponse> items, long totalElements) {
  }

  /**
   * Write payload for {@code POST /} (create). {@code venueId} is optional — the row may be
   * created before the venue exists and linked later. {@code sourceAssetId} is optional provenance.
   * {@code label} is the optional human-readable name of the source (title or file name).
   */
  public record VenueTextContentWriteRequest(
      UUID venueId,
      UUID sourceAssetId,
      String label,
      @NotBlank String content) {
  }

  /**
   * Partial-update payload. Only non-null fields are overwritten. There is no way to clear
   * {@code venueId} or {@code sourceAssetId} to {@code null} via PATCH — use the link endpoint
   * to set {@code venueId} explicitly.
   */
  public record VenueTextContentPatchRequest(
      String label,
      String content) {
  }

  /**
   * Payload for the link endpoint — sets the {@code venueId} of a venue-less row.
   */
  public record VenueTextContentLinkRequest(
      UUID venueId) {
  }

  /**
   * Single item in a semantic search result page.
   *
   * <p>Carries the full projection plus a {@code similarity} score in [0, 1]
   * (1 = identical), derived from {@code 1 - cosine_distance}.
   */
  public record VenueTextContentSemanticSearchResult(
      UUID id,
      UUID venueId,
      UUID sourceAssetId,
      String label,
      String content,
      Instant createdAt,
      Instant updatedAt,
      double similarity) {
  }

  /**
   * Semantic search result page.
   *
   * @param items         ranked by similarity descending
   * @param totalElements total number of embedded rows that had an embedding at search time
   */
  public record VenueTextContentSemanticSearchResponse(
      List<VenueTextContentSemanticSearchResult> items,
      long totalElements) {
  }

  /**
   * Source-text (text-content) count for one venue. Computed by a {@code COUNT(*)} query;
   * no rows are loaded.
   */
  public record VenueTextContentCountResponse(UUID venueId, long total) {
  }
}
