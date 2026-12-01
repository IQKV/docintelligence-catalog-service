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

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;

import com.iqkv.docintelligence.venue.VenueAsset;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Happy-path tests for {@link VenueAssetDtoMapper}.
 */
class VenueAssetDtoMapperTest {

  private static final UUID ASSET_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
  private static final UUID VENUE_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
  private static final UUID UPLOADED_BY = UUID.fromString("33333333-3333-3333-3333-333333333333");
  private static final Instant CREATED_AT = Instant.parse("2026-01-01T00:00:00Z");
  private static final Instant UPDATED_AT = Instant.parse("2026-01-02T00:00:00Z");

  @Test
  @DisplayName("toResponse copies every field of the asset row")
  void shouldMapResponse() {
    // Act
    final var response = VenueAssetDtoMapper.toResponse(asset());

    // Assert
    assertThat(response.id()).isEqualTo(ASSET_ID);
    assertThat(response.venueId()).isEqualTo(VENUE_ID);
    assertThat(response.assetType()).isEqualTo("PHOTO");
    assertThat(response.photoCategory()).isEqualTo("INTERIOR");
    assertThat(response.displayOrder()).isZero();
    assertThat(response.label()).isEqualTo("Main hall");
    assertThat(response.fileName()).isEqualTo("hall.jpg");
    assertThat(response.contentType()).isEqualTo("image/jpeg");
    assertThat(response.sizeBytes()).isEqualTo(1024L);
    assertThat(response.s3Key()).isEqualTo("venues/1/hall.jpg");
    assertThat(response.uploadedBy()).isEqualTo(UPLOADED_BY);
    assertThat(response.status()).isEqualTo(VenueAsset.STATUS_UPLOADED);
    assertThat(response.failureReason()).isEqualTo("none");
    assertThat(response.createdAt()).isEqualTo(CREATED_AT);
    assertThat(response.updatedAt()).isEqualTo(UPDATED_AT);
  }

  @Test
  @DisplayName("toPublicResponse replaces the object key with the resolved url")
  void shouldMapPublicResponse() {
    // Act
    final var response = VenueAssetDtoMapper.toPublicResponse(asset(), "https://cdn.example.com/hall.jpg");

    // Assert
    assertThat(response.id()).isEqualTo(ASSET_ID);
    assertThat(response.venueId()).isEqualTo(VENUE_ID);
    assertThat(response.sourceUrl()).isEqualTo("https://cdn.example.com/hall.jpg");
    assertThat(response.uploadedBy()).isEqualTo(UPLOADED_BY);
    assertThat(response.createdAt()).isEqualTo(CREATED_AT);
  }

  private static VenueAsset asset() {
    final VenueAsset asset = new VenueAsset();
    asset.setId(ASSET_ID);
    asset.setVenueId(VENUE_ID);
    asset.setAssetType("PHOTO");
    asset.setPhotoCategory("INTERIOR");
    asset.setDisplayOrder(0);
    asset.setLabel("Main hall");
    asset.setFileName("hall.jpg");
    asset.setContentType("image/jpeg");
    asset.setSizeBytes(1024L);
    asset.setS3Key("venues/1/hall.jpg");
    asset.setUploadedBy(UPLOADED_BY);
    asset.setStatus(VenueAsset.STATUS_UPLOADED);
    asset.setFailureReason("none");
    asset.setCreatedAt(CREATED_AT);
    asset.setUpdatedAt(UPDATED_AT);
    return asset;
  }
}
