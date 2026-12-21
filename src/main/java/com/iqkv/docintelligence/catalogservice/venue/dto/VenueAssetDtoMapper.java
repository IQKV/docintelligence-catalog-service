package com.iqkv.docintelligence.catalogservice.venue.dto;

import com.iqkv.docintelligence.venue.VenueAsset;

/**
 * Static mapper between the {@link VenueAsset} domain model and the {@link VenueAssetDtos}
 * response records. No Spring bean — stateless conversion only.
 */
public final class VenueAssetDtoMapper {

  private VenueAssetDtoMapper() {
  }

  public static VenueAssetDtos.VenueAssetResponse toResponse(final VenueAsset asset) {
    return new VenueAssetDtos.VenueAssetResponse(
        asset.getId(),
        asset.getVenueId(),
        asset.getAssetType(),
        asset.getPhotoCategory(),
        asset.getDisplayOrder(),
        asset.getLabel(),
        asset.getFileName(),
        asset.getContentType(),
        asset.getSizeBytes(),
        asset.getS3Key(),
        asset.getUploadedBy(),
        asset.getStatus(),
        asset.getFailureReason(),
        asset.getCreatedAt(),
        asset.getUpdatedAt());
  }

  public static VenueAssetDtos.VenueAssetPublicResponse toPublicResponse(final VenueAsset asset,
                                                                         final String sourceUrl) {
    return new VenueAssetDtos.VenueAssetPublicResponse(
        asset.getId(),
        asset.getVenueId(),
        asset.getAssetType(),
        asset.getPhotoCategory(),
        asset.getDisplayOrder(),
        asset.getLabel(),
        asset.getFileName(),
        asset.getContentType(),
        asset.getSizeBytes(),
        sourceUrl,
        asset.getUploadedBy(),
        asset.getCreatedAt(),
        asset.getUpdatedAt());
  }
}
