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

package com.iqkv.docintelligence.catalogservice.mastervenue.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.iqkv.docintelligence.venue.MasterVenue;
import com.iqkv.docintelligence.venue.MasterVenueAsset;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Happy-path tests for {@link MasterVenueDtoMapper}.
 */
class MasterVenueDtoMapperTest {

  private static final UUID VENUE_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
  private static final UUID ASSET_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
  private static final Instant CREATED_AT = Instant.parse("2026-01-01T00:00:00Z");
  private static final Instant UPDATED_AT = Instant.parse("2026-01-02T00:00:00Z");

  @Test
  @DisplayName("toResponse copies every admin field of the row")
  void shouldMapAdminResponse() {
    // Act
    final var response = MasterVenueDtoMapper.toResponse(masterVenue());

    // Assert
    assertThat(response.id()).isEqualTo(VENUE_ID);
    assertThat(response.name()).isEqualTo("Grand Hall");
    assertThat(response.address()).isEqualTo("1 Main St");
    assertThat(response.city()).isEqualTo("Sofia");
    assertThat(response.locationLat()).isEqualByComparingTo("42.69");
    assertThat(response.locationLng()).isEqualByComparingTo("23.32");
    assertThat(response.metadata()).isEqualTo("{\"capacity\":500}");
    assertThat(response.confidence()).isEqualByComparingTo("0.9");
    assertThat(response.source()).isEqualTo("crawler");
    assertThat(response.primaryPhotoUrl()).isEqualTo("https://cdn.example.com/hall.jpg");
    assertThat(response.createdAt()).isEqualTo(CREATED_AT);
    assertThat(response.updatedAt()).isEqualTo(UPDATED_AT);
  }

  @Test
  @DisplayName("toPublicResponse keeps the safe fields")
  void shouldMapPublicResponse() {
    // Act
    final var response = MasterVenueDtoMapper.toPublicResponse(masterVenue());

    // Assert
    assertThat(response.id()).isEqualTo(VENUE_ID);
    assertThat(response.name()).isEqualTo("Grand Hall");
    assertThat(response.address()).isEqualTo("1 Main St");
    assertThat(response.city()).isEqualTo("Sofia");
    assertThat(response.primaryPhotoUrl()).isEqualTo("https://cdn.example.com/hall.jpg");
    assertThat(response.createdAt()).isEqualTo(CREATED_AT);
  }

  @Test
  @DisplayName("toSummaryView keeps the list projection fields")
  void shouldMapSummaryView() {
    // Act
    final var view = MasterVenueDtoMapper.toSummaryView(masterVenue());

    // Assert
    assertThat(view.id()).isEqualTo(VENUE_ID);
    assertThat(view.name()).isEqualTo("Grand Hall");
    assertThat(view.city()).isEqualTo("Sofia");
    assertThat(view.locationLat()).isEqualByComparingTo("42.69");
    assertThat(view.primaryPhotoUrl()).isEqualTo("https://cdn.example.com/hall.jpg");
  }

  @Test
  @DisplayName("toPublicAssetView keeps the asset fields the tenant tier exposes")
  void shouldMapPublicAssetView() {
    // Act
    final var view = MasterVenueDtoMapper.toPublicAssetView(masterVenueAsset());

    // Assert
    assertThat(view.id()).isEqualTo(ASSET_ID);
    assertThat(view.assetType()).isEqualTo("PHOTO");
    assertThat(view.photoCategory()).isEqualTo("EXTERIOR");
    assertThat(view.displayOrder()).isEqualTo(1);
    assertThat(view.s3Key()).isEqualTo("master-catalog/venues/1/facade.jpg");
    assertThat(view.createdAt()).isEqualTo(CREATED_AT);
  }

  @Test
  @DisplayName("toAdminAssetView exposes the ingestion provenance")
  void shouldMapAdminAssetView() {
    // Act
    final var view = MasterVenueDtoMapper.toAdminAssetView(masterVenueAsset());

    // Assert
    assertThat(view.id()).isEqualTo(ASSET_ID);
    assertThat(view.sourceUrl()).isEqualTo("https://cdn.example.com/facade.jpg");
    assertThat(view.provider()).isEqualTo("example");
  }

  @Test
  @DisplayName("toEntity generates an id and applies the documented defaults")
  void shouldCreateEntityWithDefaults() {
    // Arrange
    final var request = new MasterVenueDtos.MasterVenueWriteRequest(
        "Grand Hall", "1 Main St", "Sofia",
        new BigDecimal("42.69"), new BigDecimal("23.32"), null, null, "manual");

    // Act
    final MasterVenue venue = MasterVenueDtoMapper.toEntity(request);

    // Assert
    assertThat(venue.getId()).isNotNull();
    assertThat(venue.getName()).isEqualTo("Grand Hall");
    assertThat(venue.getAddress()).isEqualTo("1 Main St");
    assertThat(venue.getMetadata()).isEqualTo("{\"_schema_version\":1}");
    assertThat(venue.getConfidence()).isEqualByComparingTo("1");
    assertThat(venue.getSource()).isEqualTo("manual");
  }

  @Test
  @DisplayName("applyWrite overwrites every field, including explicit curation values")
  void shouldApplyWrite() {
    // Arrange
    final MasterVenue venue = masterVenue();
    final var request = new MasterVenueDtos.MasterVenueWriteRequest(
        "New Name", null, null, null, null,
        "{\"capacity\":10}", new BigDecimal("0.5"), "manual");

    // Act
    MasterVenueDtoMapper.applyWrite(venue, request);

    // Assert
    assertThat(venue.getName()).isEqualTo("New Name");
    assertThat(venue.getAddress()).isNull();
    assertThat(venue.getMetadata()).isEqualTo("{\"capacity\":10}");
    assertThat(venue.getConfidence()).isEqualByComparingTo("0.5");
    assertThat(venue.getSource()).isEqualTo("manual");
  }

  @Test
  @DisplayName("applyPatch overwrites only the non-null fields")
  void shouldApplyPatchOnlyNonNullFields() {
    // Arrange
    final MasterVenue venue = masterVenue();

    // Act: every field present
    MasterVenueDtoMapper.applyPatch(venue, new MasterVenueDtos.MasterVenuePatchRequest(
        "Patched", "2 Side St", "Plovdiv",
        new BigDecimal("42.10"), new BigDecimal("24.20"),
        "{\"capacity\":20}", new BigDecimal("0.4"), "manual"));

    // Assert
    assertThat(venue.getName()).isEqualTo("Patched");
    assertThat(venue.getCity()).isEqualTo("Plovdiv");
    assertThat(venue.getSource()).isEqualTo("manual");

    // Act: nothing present leaves the row unchanged
    MasterVenueDtoMapper.applyPatch(venue, new MasterVenueDtos.MasterVenuePatchRequest(
        null, null, null, null, null, null, null, null));

    // Assert
    assertThat(venue.getName()).isEqualTo("Patched");
    assertThat(venue.getCity()).isEqualTo("Plovdiv");
  }

  private static MasterVenue masterVenue() {
    final MasterVenue venue = new MasterVenue();
    venue.setId(VENUE_ID);
    venue.setName("Grand Hall");
    venue.setAddress("1 Main St");
    venue.setCity("Sofia");
    venue.setLocationLat(new BigDecimal("42.69"));
    venue.setLocationLng(new BigDecimal("23.32"));
    venue.setMetadata("{\"capacity\":500}");
    venue.setConfidence(new BigDecimal("0.9"));
    venue.setSource("crawler");
    venue.setPrimaryPhotoUrl("https://cdn.example.com/hall.jpg");
    venue.setCreatedAt(CREATED_AT);
    venue.setUpdatedAt(UPDATED_AT);
    return venue;
  }

  private static MasterVenueAsset masterVenueAsset() {
    final MasterVenueAsset asset = new MasterVenueAsset();
    asset.setId(ASSET_ID);
    asset.setMasterVenueId(VENUE_ID);
    asset.setAssetType("PHOTO");
    asset.setPhotoCategory("EXTERIOR");
    asset.setDisplayOrder(1);
    asset.setLabel("Facade");
    asset.setFileName("facade.jpg");
    asset.setContentType("image/jpeg");
    asset.setSizeBytes(2048L);
    asset.setS3Key("master-catalog/venues/1/facade.jpg");
    asset.setSourceUrl("https://cdn.example.com/facade.jpg");
    asset.setProvider("example");
    asset.setCreatedAt(CREATED_AT);
    asset.setUpdatedAt(UPDATED_AT);
    return asset;
  }
}
