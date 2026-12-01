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

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.iqkv.docintelligence.venue.Venue;
import com.iqkv.docintelligence.venue.VenueShare;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Happy-path tests for {@link VenueDtoMapper}.
 */
class VenueDtoMapperTest {

  private static final UUID VENUE_ID = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
  private static final UUID MASTER_VENUE_ID = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
  private static final UUID CREATED_BY = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");
  private static final UUID SHARE_ID = UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd");
  private static final UUID SHARED_WITH = UUID.fromString("eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee");
  private static final UUID GRANTED_BY = UUID.fromString("ffffffff-ffff-ffff-ffff-ffffffffffff");
  private static final Instant CREATED_AT = Instant.parse("2026-01-01T00:00:00Z");
  private static final Instant UPDATED_AT = Instant.parse("2026-01-02T00:00:00Z");

  @Test
  @DisplayName("toResponse copies every admin field of the row")
  void shouldMapAdminResponse() {
    // Act
    final var response = VenueDtoMapper.toResponse(venue());

    // Assert
    assertThat(response.id()).isEqualTo(VENUE_ID);
    assertThat(response.name()).isEqualTo("Grand Hall");
    assertThat(response.description()).isEqualTo("A large event space");
    assertThat(response.address()).isEqualTo("1 Main St");
    assertThat(response.city()).isEqualTo("Sofia");
    assertThat(response.locationLat()).isEqualByComparingTo("42.69");
    assertThat(response.locationLng()).isEqualByComparingTo("23.32");
    assertThat(response.metadata()).isEqualTo("{\"capacity\":500}");
    assertThat(response.confidence()).isEqualByComparingTo("0.9");
    assertThat(response.source()).isEqualTo("manual");
    assertThat(response.masterVenueId()).isEqualTo(MASTER_VENUE_ID);
    assertThat(response.createdBy()).isEqualTo(CREATED_BY);
    assertThat(response.visibility()).isEqualTo(Venue.VISIBILITY_PUBLIC);
    assertThat(response.createdAt()).isEqualTo(CREATED_AT);
    assertThat(response.updatedAt()).isEqualTo(UPDATED_AT);
  }

  @Test
  @DisplayName("toSummaryView keeps the list fields and the resolved photo url")
  void shouldMapSummaryView() {
    // Act
    final var view = VenueDtoMapper.toSummaryView(venue(), "https://cdn.example.com/photo.jpg");

    // Assert
    assertThat(view.id()).isEqualTo(VENUE_ID);
    assertThat(view.name()).isEqualTo("Grand Hall");
    assertThat(view.city()).isEqualTo("Sofia");
    assertThat(view.locationLat()).isEqualByComparingTo("42.69");
    assertThat(view.primaryPhotoUrl()).isEqualTo("https://cdn.example.com/photo.jpg");
    assertThat(view.masterVenueId()).isEqualTo(MASTER_VENUE_ID);
  }

  @Test
  @DisplayName("toEntity generates an id and applies the documented defaults")
  void shouldCreateEntityWithDefaults() {
    // Arrange
    final var request = new VenueDtos.VenueWriteRequest(
        "Grand Hall", "A large event space", "1 Main St", "Sofia",
        new BigDecimal("42.69"), new BigDecimal("23.32"), null, null, "manual", null, null);

    // Act
    final Venue venue = VenueDtoMapper.toEntity(request);

    // Assert
    assertThat(venue.getId()).isNotNull();
    assertThat(venue.getName()).isEqualTo("Grand Hall");
    assertThat(venue.getMetadata()).isEqualTo("{\"_schema_version\":1}");
    assertThat(venue.getConfidence()).isEqualByComparingTo("1");
    assertThat(venue.getVisibility()).isEqualTo(Venue.VISIBILITY_PUBLIC);
    assertThat(venue.getCreatedBy()).isNull();
  }

  @Test
  @DisplayName("applyWrite overwrites every field, including explicit curation values")
  void shouldApplyWrite() {
    // Arrange
    final Venue venue = venue();
    final var request = new VenueDtos.VenueWriteRequest(
        "New Name", null, null, null, null, null,
        "{\"capacity\":10}", new BigDecimal("0.5"), "manual", null, Venue.VISIBILITY_PRIVATE);

    // Act
    VenueDtoMapper.applyWrite(venue, request);

    // Assert
    assertThat(venue.getName()).isEqualTo("New Name");
    assertThat(venue.getDescription()).isNull();
    assertThat(venue.getMetadata()).isEqualTo("{\"capacity\":10}");
    assertThat(venue.getConfidence()).isEqualByComparingTo("0.5");
    assertThat(venue.getVisibility()).isEqualTo(Venue.VISIBILITY_PRIVATE);
  }

  @Test
  @DisplayName("applyPatch overwrites only the non-null fields")
  void shouldApplyPatchOnlyNonNullFields() {
    // Arrange
    final Venue venue = venue();

    // Act: every field present
    VenueDtoMapper.applyPatch(venue, new VenueDtos.VenuePatchRequest(
        "Patched", "New description", "2 Side St", "Plovdiv",
        new BigDecimal("42.10"), new BigDecimal("24.20"),
        "{\"capacity\":20}", new BigDecimal("0.4"), "admin", null, Venue.VISIBILITY_PRIVATE));

    // Assert
    assertThat(venue.getName()).isEqualTo("Patched");
    assertThat(venue.getCity()).isEqualTo("Plovdiv");
    assertThat(venue.getSource()).isEqualTo("admin");
    assertThat(venue.getVisibility()).isEqualTo(Venue.VISIBILITY_PRIVATE);

    // Act: nothing present leaves the row unchanged
    VenueDtoMapper.applyPatch(venue, new VenueDtos.VenuePatchRequest(
        null, null, null, null, null, null, null, null, null, null, null));

    // Assert
    assertThat(venue.getName()).isEqualTo("Patched");
    assertThat(venue.getCity()).isEqualTo("Plovdiv");
  }

  @Test
  @DisplayName("toPublicResponse keeps the safe fields and drops the curation signals")
  void shouldMapPublicResponse() {
    // Act
    final var response = VenueDtoMapper.toPublicResponse(venue(), "https://cdn.example.com/photo.jpg");

    // Assert
    assertThat(response.id()).isEqualTo(VENUE_ID);
    assertThat(response.name()).isEqualTo("Grand Hall");
    assertThat(response.primaryPhotoUrl()).isEqualTo("https://cdn.example.com/photo.jpg");
    assertThat(response.metadata()).isEqualTo("{\"capacity\":500}");
    assertThat(response.masterVenueId()).isEqualTo(MASTER_VENUE_ID);
    assertThat(response.visibility()).isEqualTo(Venue.VISIBILITY_PUBLIC);
  }

  @Test
  @DisplayName("toPublicSemanticResult narrows the admin result to the safe projection")
  void shouldMapPublicSemanticResult() {
    // Arrange
    final var result = new VenueDtos.VenueSemanticSearchResult(
        VENUE_ID, "Grand Hall", "1 Main St", "Sofia",
        new BigDecimal("42.69"), new BigDecimal("23.32"),
        "https://cdn.example.com/photo.jpg", "{\"capacity\":500}",
        new BigDecimal("0.9"), "manual", MASTER_VENUE_ID, CREATED_AT, UPDATED_AT, 0.87);

    // Act
    final var mapped = VenueDtoMapper.toPublicSemanticResult(result);

    // Assert
    assertThat(mapped.id()).isEqualTo(VENUE_ID);
    assertThat(mapped.name()).isEqualTo("Grand Hall");
    assertThat(mapped.primaryPhotoUrl()).isEqualTo("https://cdn.example.com/photo.jpg");
    assertThat(mapped.masterVenueId()).isEqualTo(MASTER_VENUE_ID);
    assertThat(mapped.similarity()).isEqualTo(0.87);
  }

  @Test
  @DisplayName("toPublicEntity assigns the owner and falls back to the default visibility")
  void shouldCreatePublicEntityWithDefaultVisibility() {
    // Arrange
    final var request = new VenueDtos.VenuePublicWriteRequest(
        "Grand Hall", "A large event space", "1 Main St", "Sofia",
        new BigDecimal("42.69"), new BigDecimal("23.32"), MASTER_VENUE_ID, null);

    // Act
    final Venue venue = VenueDtoMapper.toPublicEntity(request, CREATED_BY, Venue.VISIBILITY_PRIVATE);

    // Assert
    assertThat(venue.getId()).isNotNull();
    assertThat(venue.getCreatedBy()).isEqualTo(CREATED_BY);
    assertThat(venue.getName()).isEqualTo("Grand Hall");
    assertThat(venue.getMasterVenueId()).isEqualTo(MASTER_VENUE_ID);
    assertThat(venue.getVisibility()).isEqualTo(Venue.VISIBILITY_PRIVATE);
  }

  @Test
  @DisplayName("toPublicEntity honours an explicit visibility")
  void shouldCreatePublicEntityWithExplicitVisibility() {
    // Arrange
    final var request = new VenueDtos.VenuePublicWriteRequest(
        "Grand Hall", null, null, null, null, null, null, Venue.VISIBILITY_PUBLIC);

    // Act
    final Venue venue = VenueDtoMapper.toPublicEntity(request, CREATED_BY, Venue.VISIBILITY_PRIVATE);

    // Assert
    assertThat(venue.getVisibility()).isEqualTo(Venue.VISIBILITY_PUBLIC);
  }

  @Test
  @DisplayName("applyPublicWrite updates the tenant fields but leaves curation untouched")
  void shouldApplyPublicWrite() {
    // Arrange
    final Venue venue = venue();

    // Act: null visibility keeps the current value
    VenueDtoMapper.applyPublicWrite(venue, new VenueDtos.VenuePublicWriteRequest(
        "Tenant Name", "Tenant description", "3 New St", "Varna",
        new BigDecimal("43.20"), new BigDecimal("27.90"), null, null));

    // Assert
    assertThat(venue.getName()).isEqualTo("Tenant Name");
    assertThat(venue.getMasterVenueId()).isNull();
    assertThat(venue.getVisibility()).isEqualTo(Venue.VISIBILITY_PUBLIC);
    assertThat(venue.getMetadata()).isEqualTo("{\"capacity\":500}");
    assertThat(venue.getSource()).isEqualTo("manual");
  }

  @Test
  @DisplayName("applyPublicPatch overwrites only the non-null fields")
  void shouldApplyPublicPatchOnlyNonNullFields() {
    // Arrange
    final Venue venue = venue();

    // Act: every field present
    VenueDtoMapper.applyPublicPatch(venue, new VenueDtos.VenuePublicPatchRequest(
        "Patched", "Patched description", "2 Side St", "Plovdiv",
        new BigDecimal("42.10"), new BigDecimal("24.20"), MASTER_VENUE_ID, Venue.VISIBILITY_PRIVATE));

    // Assert
    assertThat(venue.getName()).isEqualTo("Patched");
    assertThat(venue.getCity()).isEqualTo("Plovdiv");
    assertThat(venue.getVisibility()).isEqualTo(Venue.VISIBILITY_PRIVATE);

    // Act: nothing present leaves the row unchanged
    VenueDtoMapper.applyPublicPatch(venue, new VenueDtos.VenuePublicPatchRequest(
        null, null, null, null, null, null, null, null));

    // Assert
    assertThat(venue.getName()).isEqualTo("Patched");
    assertThat(venue.getCity()).isEqualTo("Plovdiv");
  }

  @Test
  @DisplayName("toShareResponse copies the share row fields")
  void shouldMapShareResponse() {
    // Arrange
    final VenueShare share = new VenueShare();
    share.setId(SHARE_ID);
    share.setVenueId(VENUE_ID);
    share.setSharedWithUserId(SHARED_WITH);
    share.setRole(VenueShare.ROLE_EDITOR);
    share.setGrantedBy(GRANTED_BY);
    share.setCreatedAt(CREATED_AT);

    // Act
    final var response = VenueDtoMapper.toShareResponse(share);

    // Assert
    assertThat(response.id()).isEqualTo(SHARE_ID);
    assertThat(response.venueId()).isEqualTo(VENUE_ID);
    assertThat(response.sharedWithUserId()).isEqualTo(SHARED_WITH);
    assertThat(response.role()).isEqualTo(VenueShare.ROLE_EDITOR);
    assertThat(response.grantedBy()).isEqualTo(GRANTED_BY);
    assertThat(response.createdAt()).isEqualTo(CREATED_AT);
  }

  private static Venue venue() {
    final Venue venue = new Venue();
    venue.setId(VENUE_ID);
    venue.setName("Grand Hall");
    venue.setDescription("A large event space");
    venue.setAddress("1 Main St");
    venue.setCity("Sofia");
    venue.setLocationLat(new BigDecimal("42.69"));
    venue.setLocationLng(new BigDecimal("23.32"));
    venue.setMetadata("{\"capacity\":500}");
    venue.setConfidence(new BigDecimal("0.9"));
    venue.setSource("manual");
    venue.setMasterVenueId(MASTER_VENUE_ID);
    venue.setCreatedBy(CREATED_BY);
    venue.setVisibility(Venue.VISIBILITY_PUBLIC);
    venue.setCreatedAt(CREATED_AT);
    venue.setUpdatedAt(UPDATED_AT);
    return venue;
  }
}
