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

package com.iqkv.docintelligence.catalogservice.infrastructure.usage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;

import com.iqkv.docintelligence.venue.VenueAssetMapper;
import com.iqkv.docintelligence.venue.VenueMapper;
import com.iqkv.foundation.tenancy.TenantContext;
import com.iqkv.foundation.usage.spi.MetricUnit;
import com.iqkv.foundation.usage.spi.SubjectType;
import com.iqkv.foundation.usage.spi.UsageSnapshot;
import com.iqkv.foundation.usage.spi.UsageSnapshotRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("UsageSnapshotRestResource Unit Tests")
class UsageSnapshotRestResourceTest {

  private static final String TENANT_KEY = "testkey";

  @Mock
  private VenueAssetMapper assetMapper;
  @Mock
  private VenueMapper venueMapper;

  private UsageSnapshotRestResource resource;

  @BeforeEach
  void setUp() {
    resource = new UsageSnapshotRestResource(assetMapper, venueMapper);
  }

  @AfterEach
  void tearDown() {
    TenantContext.clear();
  }

  private static UsageSnapshot snapshotOf(final List<UsageSnapshot> snapshots, final String metric) {
    return snapshots.stream()
        .filter(s -> metric.equals(s.metric()))
        .findFirst()
        .orElseThrow(() -> new AssertionError("Missing snapshot for metric: " + metric));
  }

  @Test
  @DisplayName("Should report object count, stored bytes and venue count when no metric filter is given")
  void shouldReportBothMetricsWhenNoFilter() {
    // Arrange
    when(assetMapper.countAll()).thenReturn(12L);
    when(assetMapper.sumSizeBytes()).thenReturn(4096L);
    when(venueMapper.countAll()).thenReturn(5L);

    // Act
    final var response = resource.snapshot(
        new UsageSnapshotRequest(SubjectType.TENANT, TENANT_KEY, List.of()));

    // Assert
    assertThat(response.snapshots()).hasSize(3);
    final var objects = snapshotOf(response.snapshots(), CatalogMetricKeys.CATALOG_OBJECTS);
    assertThat(objects.unit()).isEqualTo(MetricUnit.COUNT);
    assertThat(objects.value()).isEqualTo(12L);
    final var bytes = snapshotOf(response.snapshots(), CatalogMetricKeys.CATALOG_STORAGE_BYTES);
    assertThat(bytes.unit()).isEqualTo(MetricUnit.BYTES);
    assertThat(bytes.value()).isEqualTo(4096L);
    final var venues = snapshotOf(response.snapshots(), CatalogMetricKeys.CATALOG_VENUES);
    assertThat(venues.unit()).isEqualTo(MetricUnit.COUNT);
    assertThat(venues.value()).isEqualTo(5L);
    // The tenant scoping is confined to the request.
    assertThatThrownBy(TenantContext::getCurrentTenant).isInstanceOf(IllegalStateException.class);
  }

  @Test
  @DisplayName("Should report only the requested metric when the filter names one")
  void shouldReportOnlyRequestedMetric() {
    // Arrange
    when(assetMapper.countAll()).thenReturn(5L);

    // Act
    final var response = resource.snapshot(
        new UsageSnapshotRequest(SubjectType.TENANT, TENANT_KEY, List.of(CatalogMetricKeys.CATALOG_OBJECTS)));

    // Assert
    assertThat(response.snapshots()).hasSize(1);
    assertThat(response.snapshots().get(0).metric()).isEqualTo(CatalogMetricKeys.CATALOG_OBJECTS);
    assertThat(response.snapshots().get(0).value()).isEqualTo(5L);
    verify(assetMapper).countAll();
    verify(assetMapper, never()).sumSizeBytes();
  }

  @Test
  @DisplayName("Should report nothing when the filter names only an unrelated metric")
  void shouldOmitWhenUnrelatedMetricRequested() {
    // Act
    final var response = resource.snapshot(
        new UsageSnapshotRequest(SubjectType.TENANT, TENANT_KEY, List.of("platform.members")));

    // Assert
    assertThat(response.snapshots()).isEmpty();
    verifyNoInteractions(assetMapper);
    assertThatThrownBy(TenantContext::getCurrentTenant).isInstanceOf(IllegalStateException.class);
  }

  @Test
  @DisplayName("Should report nothing for a non-tenant subject")
  void shouldReportNothingForUserSubject() {
    // Act
    final var response = resource.snapshot(
        new UsageSnapshotRequest(SubjectType.USER, "user-1", List.of()));

    // Assert
    assertThat(response.snapshots()).isEmpty();
    verifyNoInteractions(assetMapper);
    assertThatThrownBy(TenantContext::getCurrentTenant).isInstanceOf(IllegalStateException.class);
  }
}
