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

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import com.iqkv.docintelligence.venue.VenueAssetMapper;
import com.iqkv.docintelligence.venue.VenueMapper;
import com.iqkv.foundation.tenancy.TenantContext;
import com.iqkv.foundation.usage.spi.MetricUnit;
import com.iqkv.foundation.usage.spi.SubjectType;
import com.iqkv.foundation.usage.spi.UsageSnapshot;
import com.iqkv.foundation.usage.spi.UsageSnapshotProvider;
import com.iqkv.foundation.usage.spi.UsageSnapshotRequest;
import com.iqkv.foundation.usage.spi.UsageSnapshotResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Catalog-owned metric source of truth, pulled by billing's reconciliation job.
 *
 * <p>Implements the {@link UsageSnapshotProvider} contract: for a tenant subject it returns the
 * authoritative {@code catalog.objects} and {@code catalog.storage.bytes} levels derived from the
 * tenant's {@code venue_assets} table, and the {@code catalog.venues} level derived from its
 * {@code venues} table, so gauge drift from missed or mis-applied deltas is corrected. Trusted like
 * an internal endpoint — no authentication is required because it is reachable only on the internal
 * network, mirroring the usage ingest fallback in billing.
 *
 * <p>Tenancy here is schema-per-tenant, so the request's {@code subjectKey} is set as the active
 * tenant for the duration of the query — the MyBatis schema interceptor routes {@code venue_assets}
 * and {@code venues} to {@code t_{tenantKey}}.
 */
@RestController
@RequestMapping("/api/v1/catalog")
@Tag(name = "Usage Snapshot Internal", description = "Internal usage snapshot provider — no auth required")
public class UsageSnapshotRestResource implements UsageSnapshotProvider {

  private final VenueAssetMapper assetMapper;
  private final VenueMapper venueMapper;

  public UsageSnapshotRestResource(final VenueAssetMapper assetMapper, final VenueMapper venueMapper) {
    this.assetMapper = assetMapper;
    this.venueMapper = venueMapper;
  }

  @Override
  @PostMapping(UsageSnapshotProvider.PATH)
  @Operation(
      summary = "Report authoritative usage levels",
      description = "Returns the tenant's current object count for catalog.objects, stored bytes "
                    + "for catalog.storage.bytes, and venue count for catalog.venues. A metric this "
                    + "service cannot report is omitted; the caller leaves omitted metrics "
                    + "untouched. No authentication required — the endpoint is internal-network only.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Levels reported")
  })
  public UsageSnapshotResponse snapshot(@RequestBody final UsageSnapshotRequest request) {
    if (request.subjectType() != SubjectType.TENANT) {
      return new UsageSnapshotResponse(List.of());
    }
    final List<String> metrics = request.metrics();
    final boolean wantObjects = metrics.isEmpty() || metrics.contains(CatalogMetricKeys.CATALOG_OBJECTS);
    final boolean wantBytes =
        metrics.isEmpty() || metrics.contains(CatalogMetricKeys.CATALOG_STORAGE_BYTES);
    final boolean wantVenues = metrics.isEmpty() || metrics.contains(CatalogMetricKeys.CATALOG_VENUES);
    if (!wantObjects && !wantBytes && !wantVenues) {
      return new UsageSnapshotResponse(List.of());
    }

    TenantContext.setCurrentTenant(request.subjectKey());
    try {
      final Instant observedAt = Instant.now();
      final List<UsageSnapshot> snapshots = new ArrayList<>(3);
      if (wantObjects) {
        snapshots.add(new UsageSnapshot(CatalogMetricKeys.CATALOG_OBJECTS, MetricUnit.COUNT,
            assetMapper.countAll(), observedAt));
      }
      if (wantBytes) {
        snapshots.add(new UsageSnapshot(CatalogMetricKeys.CATALOG_STORAGE_BYTES, MetricUnit.BYTES,
            assetMapper.sumSizeBytes(), observedAt));
      }
      if (wantVenues) {
        snapshots.add(new UsageSnapshot(CatalogMetricKeys.CATALOG_VENUES, MetricUnit.COUNT,
            venueMapper.countAll(), observedAt));
      }
      return new UsageSnapshotResponse(snapshots);
    } finally {
      TenantContext.clear();
    }
  }
}
