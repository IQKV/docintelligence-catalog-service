package com.iqkv.docintelligence.catalogservice.venue.dto;

import java.util.UUID;

import com.iqkv.docintelligence.venue.VenueTextContent;

/**
 * Static translation between {@link VenueTextContent} rows and the
 * {@link VenueTextContentDtos} records. No Spring bean — stateless conversion only.
 */
public final class VenueTextContentDtoMapper {

  private VenueTextContentDtoMapper() {
  }

  /**
   * Full projection of one row.
   */
  public static VenueTextContentDtos.VenueTextContentResponse toResponse(final VenueTextContent tc) {
    return new VenueTextContentDtos.VenueTextContentResponse(
        tc.getId(),
        tc.getVenueId(),
        tc.getSourceAssetId(),
        tc.getLabel(),
        tc.getContent(),
        tc.getCreatedAt(),
        tc.getUpdatedAt());
  }

  /**
   * Builds a new row from a write request, applying a generated id.
   */
  public static VenueTextContent toEntity(final VenueTextContentDtos.VenueTextContentWriteRequest request) {
    final VenueTextContent tc = new VenueTextContent();
    tc.setId(UUID.randomUUID());
    applyWrite(tc, request);
    return tc;
  }

  /**
   * Applies a full write: sets all fields from the request.
   */
  public static void applyWrite(final VenueTextContent tc,
                                final VenueTextContentDtos.VenueTextContentWriteRequest request) {
    tc.setVenueId(request.venueId());
    tc.setSourceAssetId(request.sourceAssetId());
    tc.setLabel(request.label());
    tc.setContent(request.content());
  }

  /**
   * Applies a partial update: only non-null fields are overwritten.
   */
  public static void applyPatch(final VenueTextContent tc,
                                final VenueTextContentDtos.VenueTextContentPatchRequest request) {
    if (request.label() != null) {
      tc.setLabel(request.label());
    }
    if (request.content() != null) {
      tc.setContent(request.content());
    }
  }
}
