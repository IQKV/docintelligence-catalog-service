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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.iqkv.docintelligence.catalogservice.infrastructure.messaging.CatalogUsageReporter;
import com.iqkv.docintelligence.catalogservice.infrastructure.usage.CatalogMetricKeys;
import com.iqkv.docintelligence.catalogservice.venue.dto.VenueDtos;
import com.iqkv.docintelligence.venue.Venue;
import com.iqkv.docintelligence.venue.VenueMapper;
import com.iqkv.docintelligence.venue.VenueMetadataChange;
import com.iqkv.docintelligence.venue.VenueMetadataChangeMapper;
import com.iqkv.docintelligence.venue.VenueShareMapper;
import com.iqkv.foundation.entitlement.plan.PlanQuotaExceededException;
import com.iqkv.foundation.entitlement.plan.PlanQuotaGuard;
import com.iqkv.foundation.tenancy.TenantContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
@DisplayName("VenueServiceImpl Unit Tests")
class VenueServiceImplTest {

  /**
   * The personal workspace tenant key — shared by every user, so its venues need row scoping.
   */
  private static final String PERSONAL_TENANT_KEY = "platform";

  private static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-0000000000aa");

  @Mock
  private VenueMapper venueMapper;
  @Mock
  private VenueShareMapper venueShareMapper;
  @Mock
  private VenueMetadataChangeMapper venueMetadataChangeMapper;
  @Mock
  private VenueMetadataHistoryRecorder metadataHistoryRecorder;
  @Mock
  private VenueAssetService venueAssetService;
  @Mock
  private VenueEmbeddingService embeddingService;
  @Mock
  private VenueSemanticSearchService semanticSearchService;
  @Mock
  private ObjectProvider<CatalogUsageReporter> usageReporter;
  @Mock
  private PlanQuotaGuard planQuotaGuard;

  private VenueServiceImpl service;

  @BeforeEach
  void setUp() {
    service = new VenueServiceImpl(venueMapper, venueShareMapper, venueMetadataChangeMapper,
        metadataHistoryRecorder, venueAssetService, embeddingService, semanticSearchService,
        usageReporter, planQuotaGuard);
  }

  @Test
  @DisplayName("searchVenues maps the page and the total count")
  void searchMapsPageAndCount() {
    final Venue venue = savedVenue(UUID.randomUUID(), "Grand Hall");
    when(venueMapper.search("grand", "Paris", "name", "asc", 20, 0)).thenReturn(List.of(venue));
    when(venueMapper.countSearch("grand", "Paris")).thenReturn(1L);

    final var response = service.searchVenues("grand", "Paris", "name", "asc", 20, 0);

    assertThat(response.items()).hasSize(1);
    assertThat(response.totalElements()).isEqualTo(1L);
    assertThat(response.items().get(0).name()).isEqualTo("Grand Hall");
  }

  @Test
  @DisplayName("searchVenues resolves the primary photo from the venue's photo assets")
  void searchResolvesPrimaryPhoto() {
    final UUID id = UUID.randomUUID();
    when(venueMapper.search("grand", "Paris", "name", "asc", 20, 0))
        .thenReturn(List.of(savedVenue(id, "Grand Hall")));
    when(venueMapper.countSearch("grand", "Paris")).thenReturn(1L);
    when(venueAssetService.resolvePrimaryPhotoUrl(id)).thenReturn("https://cdn.example.com/grand-hall.jpg");

    final var response = service.searchVenues("grand", "Paris", "name", "asc", 20, 0);

    assertThat(response.items().get(0).primaryPhotoUrl()).isEqualTo("https://cdn.example.com/grand-hall.jpg");
  }

  @Test
  @DisplayName("searchVenues returns a null primary photo when the venue has no photo")
  void searchWithoutPhotoReturnsNullPrimaryPhoto() {
    final UUID id = UUID.randomUUID();
    when(venueMapper.search("grand", "Paris", "name", "asc", 20, 0))
        .thenReturn(List.of(savedVenue(id, "Grand Hall")));
    when(venueMapper.countSearch("grand", "Paris")).thenReturn(1L);

    final var response = service.searchVenues("grand", "Paris", "name", "asc", 20, 0);

    assertThat(response.items().get(0).primaryPhotoUrl()).isNull();
  }

  @Test
  @DisplayName("getPublicVenue resolves the primary photo from the venue's photo assets")
  void getPublicVenueResolvesPrimaryPhoto() {
    final UUID id = UUID.randomUUID();
    when(venueMapper.findById(id)).thenReturn(Optional.of(savedVenue(id, "Grand Hall")));
    when(venueAssetService.resolvePrimaryPhotoUrl(id)).thenReturn("https://cdn.example.com/grand-hall.jpg");

    final var response = service.getPublicVenue(id, USER_ID);

    assertThat(response.primaryPhotoUrl()).isEqualTo("https://cdn.example.com/grand-hall.jpg");
  }

  @Test
  @DisplayName("getVenue returns the venue when found")
  void getVenueReturnsWhenFound() {
    final UUID id = UUID.randomUUID();
    when(venueMapper.findById(id)).thenReturn(Optional.of(savedVenue(id, "Grand Hall")));

    final var response = service.getVenue(id);

    assertThat(response.id()).isEqualTo(id);
    assertThat(response.name()).isEqualTo("Grand Hall");
  }

  @Test
  @DisplayName("getVenue throws when the venue does not exist")
  void getVenueThrowsWhenNotFound() {
    final UUID id = UUID.randomUUID();
    when(venueMapper.findById(id)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.getVenue(id))
        .isInstanceOf(VenueNotFoundException.class);
  }

  @Test
  @DisplayName("createVenue inserts and re-reads the row")
  void createInsertsAndReReads() {
    when(venueMapper.findById(any(UUID.class))).thenReturn(Optional.of(savedVenue(UUID.randomUUID(), "Grand Hall")));

    final var response = service.createVenue(new VenueDtos.VenueWriteRequest(
        "Grand Hall", null, "1 Rue", "Paris", new BigDecimal("48.856614"), new BigDecimal("2.352221"),
        null, null, "MANUAL", null, null));

    verify(venueMapper).insert(any(Venue.class));
    assertThat(response.name()).isEqualTo("Grand Hall");
  }

  @Test
  @DisplayName("createPublicVenue fails fast when the plan venue quota is exhausted")
  void createPublicVenueFailsFastWhenQuotaExceeded() {
    when(venueMapper.countAll()).thenReturn(5L);
    doThrow(new PlanQuotaExceededException(CatalogMetricKeys.CATALOG_VENUES, 5L, 1L, 5L))
        .when(planQuotaGuard).require(any(), any(), anyLong(), anyLong());

    assertThatThrownBy(() -> service.createPublicVenue(null, USER_ID, "plus"))
        .isInstanceOf(PlanQuotaExceededException.class);

    verify(planQuotaGuard).require("plus", CatalogMetricKeys.CATALOG_VENUES, 5L, 1L);
    verify(venueMapper, never()).insert(any(Venue.class));
  }

  @Test
  @DisplayName("replaceVenue applies a full replace and re-reads")
  void replaceAppliesFullReplace() {
    final UUID id = UUID.randomUUID();
    final Venue existing = savedVenue(id, "Old Name");
    when(venueMapper.findById(id)).thenReturn(Optional.of(existing));

    service.replaceVenue(id, new VenueDtos.VenueWriteRequest(
        "Grand Hall", null, "1 Rue", "Paris", null, null, null, null, "MANUAL", null, null));

    verify(venueMapper).update(existing);
    assertThat(existing.getName()).isEqualTo("Grand Hall");
    assertThat(existing.getSource()).isEqualTo("MANUAL");
  }

  @Test
  @DisplayName("replaceVenue throws when the venue does not exist")
  void replaceThrowsWhenNotFound() {
    final UUID id = UUID.randomUUID();
    when(venueMapper.findById(id)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.replaceVenue(id, new VenueDtos.VenueWriteRequest(
        "Grand Hall", null, null, null, null, null, null, null, "MANUAL", null, null)))
        .isInstanceOf(VenueNotFoundException.class);
    verify(venueMapper, never()).update(any(Venue.class));
  }

  @Test
  @DisplayName("patchVenue applies only the provided fields")
  void patchAppliesOnlyProvidedFields() {
    final UUID id = UUID.randomUUID();
    final Venue existing = savedVenue(id, "Old Name");
    when(venueMapper.findById(id)).thenReturn(Optional.of(existing));

    service.patchVenue(id, new VenueDtos.VenuePatchRequest(
        "New Name", null, null, null, null, null, null, null, null, null, null));

    verify(venueMapper).update(existing);
    assertThat(existing.getName()).isEqualTo("New Name");
    assertThat(existing.getCity()).isEqualTo("Paris"); // unchanged
  }

  @Test
  @DisplayName("deleteVenue deletes when the venue exists")
  void deleteDeletesWhenExists() {
    final UUID id = UUID.randomUUID();
    when(venueMapper.findById(id)).thenReturn(Optional.of(savedVenue(id, "Grand Hall")));

    service.deleteVenue(id);

    verify(venueMapper).deleteById(eq(id));
  }

  @Test
  @DisplayName("deleteVenue throws when the venue does not exist")
  void deleteThrowsWhenNotFound() {
    final UUID id = UUID.randomUUID();
    when(venueMapper.findById(id)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.deleteVenue(id))
        .isInstanceOf(VenueNotFoundException.class);
    verify(venueMapper, never()).deleteById(any(UUID.class));
  }

  @Test
  @DisplayName("semanticSearchPublic maps the ranked items to the tenant safe projection")
  void semanticSearchPublicMapsToSafeProjection() {
    final UUID id = UUID.randomUUID();
    final VenueDtos.VenueSemanticSearchResult adminResult = new VenueDtos.VenueSemanticSearchResult(
        id, "Grand Hall", "1 Rue", "Paris",
        new BigDecimal("48.856614"), new BigDecimal("2.352221"),
        "https://cdn.example.com/grand-hall.jpg",
        "{\"_schema_version\":1}", new BigDecimal("0.90"), "MANUAL", null,
        Instant.now(), Instant.now(), 0.87);
    final VenueDtos.VenueSemanticSearchFilters filters = new VenueDtos.VenueSemanticSearchFilters(
        "Paris", List.of("hotel"), null, null, null, List.of(), null);
    when(semanticSearchService.search("rooftop", "Paris", 20, USER_ID)).thenReturn(
        new VenueDtos.VenueSemanticSearchResponse(List.of(adminResult), 1L, filters));

    final var response = service.semanticSearchPublic("rooftop", "Paris", 20, USER_ID);

    assertThat(response.items()).hasSize(1);
    assertThat(response.totalElements()).isEqualTo(1L);
    assertThat(response.appliedFilters()).isSameAs(filters);
    final var item = response.items().get(0);
    assertThat(item.id()).isEqualTo(id);
    assertThat(item.primaryPhotoUrl()).isEqualTo("https://cdn.example.com/grand-hall.jpg");
    assertThat(item.similarity()).isEqualTo(0.87);
  }

  @Test
  @DisplayName("searchPublicVenues scopes the list to the caller in a personal workspace")
  void searchPublicVenuesScopesToCallerInPersonalWorkspace() {
    final Venue venue = savedVenue(UUID.randomUUID(), "My Hall");
    when(venueMapper.searchPersonal(USER_ID, "grand", "Paris", "name", "asc", 20, 0))
        .thenReturn(List.of(venue));
    when(venueMapper.countSearchPersonal(USER_ID, "grand", "Paris")).thenReturn(1L);

    TenantContext.setCurrentTenant(PERSONAL_TENANT_KEY);
    try {
      final var response = service.searchPublicVenues("grand", "Paris", "name", "asc", 20, 0, USER_ID);

      assertThat(response.items()).hasSize(1);
      assertThat(response.items().get(0).name()).isEqualTo("My Hall");
      assertThat(response.totalElements()).isEqualTo(1L);
    } finally {
      TenantContext.clear();
    }
  }

  @Test
  @DisplayName("countPublicVenues returns the tenant-wide total in an organization workspace")
  void countPublicVenuesReturnsTenantTotalOutsidePersonalWorkspace() {
    when(venueMapper.countAll()).thenReturn(12L);

    final var response = service.countPublicVenues(USER_ID);

    assertThat(response.total()).isEqualTo(12L);
    verify(venueMapper, never()).countPersonal(any(UUID.class));
  }

  @Test
  @DisplayName("countPublicVenues scopes the total to the caller in a personal workspace")
  void countPublicVenuesScopesToCallerInPersonalWorkspace() {
    when(venueMapper.countPersonal(USER_ID)).thenReturn(3L);

    TenantContext.setCurrentTenant(PERSONAL_TENANT_KEY);
    try {
      final var response = service.countPublicVenues(USER_ID);

      assertThat(response.total()).isEqualTo(3L);
    } finally {
      TenantContext.clear();
    }
    verify(venueMapper, never()).countAll();
  }

  @Test
  @DisplayName("getPublicVenue scopes to the caller in a personal workspace")
  void getPublicVenueScopesToCallerInPersonalWorkspace() {
    final UUID id = UUID.randomUUID();
    when(venueMapper.findByIdForUser(id, USER_ID)).thenReturn(Optional.of(savedVenue(id, "My Hall")));

    TenantContext.setCurrentTenant(PERSONAL_TENANT_KEY);
    try {
      final var response = service.getPublicVenue(id, USER_ID);

      assertThat(response.id()).isEqualTo(id);
    } finally {
      TenantContext.clear();
    }
    verify(venueMapper, never()).findById(any(UUID.class));
  }

  @Test
  @DisplayName("getPublicVenue denies a venue the caller neither owns nor has shared, in a personal workspace")
  void getPublicVenueDeniesForeignVenueInPersonalWorkspace() {
    final UUID id = UUID.randomUUID();
    when(venueMapper.findByIdForUser(id, USER_ID)).thenReturn(Optional.empty());
    when(venueMapper.findById(id)).thenReturn(Optional.of(savedVenue(id, "Foreign Hall")));

    TenantContext.setCurrentTenant(PERSONAL_TENANT_KEY);
    try {
      assertThatThrownBy(() -> service.getPublicVenue(id, USER_ID))
          .isInstanceOf(AccessDeniedException.class);
    } finally {
      TenantContext.clear();
    }
  }

  @Test
  @DisplayName("getMetadataFieldHistory maps the field's changes to the response")
  void getMetadataFieldHistoryMapsChanges() {
    final UUID id = UUID.randomUUID();
    when(venueMapper.findById(id)).thenReturn(Optional.of(savedVenue(id, "Grand Hall")));
    final VenueMetadataChange change = new VenueMetadataChange();
    change.setId(UUID.randomUUID());
    change.setVenueId(id);
    change.setFieldGroup("capacity");
    change.setFieldName("max_total");
    change.setOldValue("100");
    change.setNewValue("120");
    change.setChangeSource(VenueMetadataChange.SOURCE_MANUAL);
    change.setCreatedBy(USER_ID);
    change.setCreatedAt(Instant.now());
    when(venueMetadataChangeMapper.findByVenueAndField(id, "max_total")).thenReturn(List.of(change));

    final var response = service.getMetadataFieldHistory(id, "max_total", USER_ID);

    assertThat(response.items()).hasSize(1);
    final var item = response.items().get(0);
    assertThat(item.fieldName()).isEqualTo("max_total");
    assertThat(item.oldValue()).isEqualTo("100");
    assertThat(item.newValue()).isEqualTo("120");
    assertThat(item.changeSource()).isEqualTo("MANUAL");
    assertThat(item.createdBy()).isEqualTo(USER_ID);
  }

  @Test
  @DisplayName("getMetadataFieldHistory throws when the venue does not exist")
  void getMetadataFieldHistoryThrowsWhenVenueMissing() {
    final UUID id = UUID.randomUUID();
    when(venueMapper.findById(id)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.getMetadataFieldHistory(id, "max_total", USER_ID))
        .isInstanceOf(VenueNotFoundException.class);
    verify(venueMetadataChangeMapper, never()).findByVenueAndField(any(UUID.class), any(String.class));
  }

  @Test
  @DisplayName("getMetadataFieldHistory ignores per-user scoping for a platform admin request")
  void getMetadataFieldHistoryBypassesUserScopeForPlatformAdmin() {
    final UUID id = UUID.randomUUID();
    when(venueMapper.findById(id)).thenReturn(Optional.of(savedVenue(id, "Grand Hall")));
    when(venueMetadataChangeMapper.findByVenueAndField(id, "max_total")).thenReturn(List.of());

    TenantContext.setCurrentTenant(PERSONAL_TENANT_KEY);
    try {
      final var response = service.getMetadataFieldHistory(id, "max_total", null);

      assertThat(response.items()).isEmpty();
    } finally {
      TenantContext.clear();
    }
    verify(venueMapper, never()).findByIdForUser(any(UUID.class), any(UUID.class));
  }

  @Test
  @DisplayName("getMetadataChanges maps the venue's changes, passing limit and offset through")
  void getMetadataChangesMapsChanges() {
    final UUID id = UUID.randomUUID();
    when(venueMapper.findById(id)).thenReturn(Optional.of(savedVenue(id, "Grand Hall")));
    final VenueMetadataChange change = new VenueMetadataChange();
    change.setId(UUID.randomUUID());
    change.setVenueId(id);
    change.setFieldGroup("capacity");
    change.setFieldName("max_total");
    change.setOldValue("100");
    change.setNewValue("120");
    change.setChangeSource(VenueMetadataChange.SOURCE_IMPORT);
    change.setCreatedBy(USER_ID);
    change.setCreatedAt(Instant.now());
    when(venueMetadataChangeMapper.findByVenueId(id, 3, 0)).thenReturn(List.of(change));

    final var response = service.getMetadataChanges(id, 3, 0, USER_ID);

    assertThat(response.items()).hasSize(1);
    final var item = response.items().get(0);
    assertThat(item.fieldName()).isEqualTo("max_total");
    assertThat(item.changeSource()).isEqualTo("IMPORT");
    verify(venueMetadataChangeMapper).findByVenueId(id, 3, 0);
  }

  @Test
  @DisplayName("getMetadataChanges throws when the venue does not exist")
  void getMetadataChangesThrowsWhenVenueMissing() {
    final UUID id = UUID.randomUUID();
    when(venueMapper.findById(id)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.getMetadataChanges(id, 3, 0, USER_ID))
        .isInstanceOf(VenueNotFoundException.class);
    verify(venueMetadataChangeMapper, never()).findByVenueId(any(UUID.class), anyInt(), anyInt());
  }

  @Test
  @DisplayName("getMetadataChanges ignores per-user scoping for a platform admin request")
  void getMetadataChangesBypassesUserScopeForPlatformAdmin() {
    final UUID id = UUID.randomUUID();
    when(venueMapper.findById(id)).thenReturn(Optional.of(savedVenue(id, "Grand Hall")));
    when(venueMetadataChangeMapper.findByVenueId(id, 3, 0)).thenReturn(List.of());

    TenantContext.setCurrentTenant(PERSONAL_TENANT_KEY);
    try {
      final var response = service.getMetadataChanges(id, 3, 0, null);

      assertThat(response.items()).isEmpty();
    } finally {
      TenantContext.clear();
    }
    verify(venueMapper, never()).findByIdForUser(any(UUID.class), any(UUID.class));
  }

  @Test
  @DisplayName("patchVenueMetadata records the diff with the requesting author")
  void patchVenueMetadataRecordsHistory() {
    final UUID id = UUID.randomUUID();
    final String before =
        "{\"_schema_version\":1,\"items\":[{\"group\":\"capacity\",\"field\":\"max_total\",\"value\":100}]}";
    final Venue existing = savedVenue(id, "Grand Hall");
    existing.setMetadata(before);
    when(venueMapper.findByIdForUser(id, USER_ID)).thenReturn(Optional.of(existing));
    when(venueMapper.findById(id)).thenReturn(Optional.of(existing));
    final String after = "{\"_schema_version\":1}";

    service.patchVenueMetadata(id, after, USER_ID);

    verify(metadataHistoryRecorder).record(id, before, after, USER_ID);
  }

  @Test
  @DisplayName("deleteVenue removes the venue's metadata history")
  void deleteVenueRemovesMetadataHistory() {
    final UUID id = UUID.randomUUID();
    when(venueMapper.findById(id)).thenReturn(Optional.of(savedVenue(id, "Grand Hall")));

    service.deleteVenue(id);

    verify(venueMetadataChangeMapper).deleteByVenueId(id);
  }

  @Test
  @DisplayName("deletePublicVenue removes the owner's venue metadata history")
  void deletePublicVenueRemovesMetadataHistory() {
    final UUID id = UUID.randomUUID();
    final Venue venue = savedVenue(id, "My Hall");
    venue.setCreatedBy(USER_ID);
    when(venueMapper.findById(id)).thenReturn(Optional.of(venue));

    service.deletePublicVenue(id, USER_ID);

    verify(venueMetadataChangeMapper).deleteByVenueId(id);
  }

  private Venue savedVenue(final UUID id, final String name) {
    final Venue venue = new Venue();
    venue.setId(id);
    venue.setName(name);
    venue.setAddress("1 Rue");
    venue.setCity("Paris");
    venue.setLocationLat(new BigDecimal("48.856614"));
    venue.setLocationLng(new BigDecimal("2.352221"));
    venue.setMetadata("{\"_schema_version\":1}");
    venue.setConfidence(new BigDecimal("1.00"));
    venue.setSource("MANUAL");
    venue.setCreatedAt(Instant.now());
    venue.setUpdatedAt(Instant.now());
    return venue;
  }
}
