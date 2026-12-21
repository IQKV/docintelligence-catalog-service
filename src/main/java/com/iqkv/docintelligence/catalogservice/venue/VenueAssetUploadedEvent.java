package com.iqkv.docintelligence.catalogservice.venue;

import java.util.UUID;

/**
 * Published after a venue asset upload is confirmed and committed, announcing work for
 * {@code docintelligence-catalog-processing-worker}: read the stored object and derive a venue
 * record from it.
 *
 * <p>{@code venueId} is {@code null} for the import flow (the venue does not exist yet) and the
 * worker sets it once it has created and linked the venue. {@code tenantKey} is carried because the
 * consumer has no request context to resolve it from.
 */
public record VenueAssetUploadedEvent(
    String tenantKey,
    UUID assetId,
    UUID venueId,
    String assetType,
    String contentType,
    String fileName,
    String s3Key) {
}
