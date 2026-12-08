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

import java.util.UUID;

import com.iqkv.docintelligence.catalogservice.venue.dto.VenueAssetDtos;

/**
 * Asset operations over a tenant venue record.
 *
 * <p>Implements the two-phase presigned upload flow for venue assets: {@link #initiateUpload} mints
 * a tenant-scoped object key and a presigned PUT URL (no row is persisted), then
 * {@link #confirmUpload} validates the object key, verifies the object exists in storage, and
 * persists a {@code venue_assets} row. List, photos and detail reads are tenant-scoped (the active
 * tenant schema isolates rows).
 *
 * <p>The owning venue is optional. The venue-scoped overloads take it from the request path and
 * throw {@link VenueNotFoundException} when that venue does not exist; the venue-less overloads are
 * the import flow — a document is uploaded first and {@code docintelligence-catalog-processing-worker}
 * derives the venue from it, so the confirmed row starts with {@code venueId == null} and status
 * {@code UPLOADED}. {@link #getAsset} additionally throws {@link VenueAssetNotFoundException} when
 * the asset does not exist or is not owned by the named venue.
 */
public interface VenueAssetService {

  VenueAssetDtos.InitiateAssetUploadResponse initiateUpload(UUID venueId,
                                                            VenueAssetDtos.InitiateAssetUploadRequest request,
                                                            UUID uploadedBy);

  /**
   * Venue-less variant of {@link #initiateUpload} for the import flow — the object key omits the
   * venue segment because no venue exists yet.
   */
  VenueAssetDtos.InitiateAssetUploadResponse initiateUpload(VenueAssetDtos.InitiateAssetUploadRequest request,
                                                            UUID uploadedBy);

  /**
   * Confirms a venue-scoped upload and persists the asset, enforcing the caller's plan quota for
   * the storage metric ({@code catalog.storage.bytes}) before the row is written. {@code planCode}
   * is the JWT {@code plan_code} claim, or {@code null} when the caller has no active subscription
   * (treated as unlimited) — admin surfaces pass {@code null} and stay unguarded.
   */
  VenueAssetDtos.VenueAssetResponse confirmUpload(UUID venueId, UUID assetId,
                                                  VenueAssetDtos.ConfirmAssetUploadRequest request,
                                                  UUID uploadedBy, String planCode);

  /**
   * Venue-less variant of {@link #confirmUpload} for the import flow — the persisted row has a
   * {@code null} {@code venueId} and is queued for the processing worker. {@code planCode} carries
   * the same plan-quota semantics as the venue-scoped overload.
   */
  VenueAssetDtos.VenueAssetResponse confirmUpload(UUID assetId,
                                                  VenueAssetDtos.ConfirmAssetUploadRequest request,
                                                  UUID uploadedBy, String planCode);

  VenueAssetDtos.VenueAssetListResponse listAssets(UUID venueId);

  VenueAssetDtos.VenueAssetListResponse listPhotos(UUID venueId);

  VenueAssetDtos.VenueAssetPublicListResponse listPhotosPublic(UUID venueId);

  /**
   * Photos of the master-catalog venue this venue is linked to — the reference gallery shown
   * beneath the venue's own photos. Each item carries a time-limited presigned GET URL in
   * {@code sourceUrl}. Returns an empty page when the venue has no master link, and throws
   * {@link VenueNotFoundException} when the venue does not exist.
   *
   * @param venueId the tenant venue whose master-catalog link is resolved
   * @return the master venue's photos, or an empty page when the venue has no master link
   */
  VenueAssetDtos.VenueAssetPublicListResponse listMasterPhotos(UUID venueId);

  /**
   * Resolves a fresh presigned GET URL for the venue's primary photo — the first PHOTO asset by
   * display order. Resolved at read time because a presigned URL is time-limited and cannot be
   * persisted; returns {@code null} when the venue has no photo.
   *
   * @param venueId the venue to resolve the primary photo for
   * @return a presigned GET URL for the first photo, or {@code null} when the venue has no photo
   */
  String resolvePrimaryPhotoUrl(UUID venueId);

  VenueAssetDtos.VenueAssetResponse getAsset(UUID venueId, UUID assetId);

  /**
   * Mints a presigned GET URL for the stored object of one venue-owned asset, so the caller can
   * render it inline (images and PDFs alike). Throws {@link VenueNotFoundException} when the venue
   * does not exist and {@link VenueAssetNotFoundException} when the asset does not exist or is not
   * owned by the named venue.
   */
  VenueAssetDtos.VenueAssetPreviewUrlResponse getPreviewUrl(UUID venueId, UUID assetId);

  /**
   * Reads one asset by id alone, without requiring a venue — the import flow polls this to watch
   * the asset move from {@code UPLOADED} to {@code EXTRACTED}. Throws
   * {@link VenueAssetNotFoundException} when the asset does not exist.
   */
  VenueAssetDtos.VenueAssetResponse getAssetById(UUID assetId);

  /**
   * Returns the asset count breakdown for one venue — total, photos, and documents — using
   * three {@code COUNT(*)} queries rather than loading any collection.
   * Throws {@link VenueNotFoundException} when the venue does not exist.
   *
   * @param venueId the venue to count assets for
   * @return asset counts broken down by type
   */
  VenueAssetDtos.VenueAssetCountResponse countAssets(UUID venueId);

  void deleteAsset(UUID venueId, UUID assetId);
}
