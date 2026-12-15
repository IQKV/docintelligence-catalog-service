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

import java.math.BigDecimal;
import java.util.UUID;

import com.iqkv.docintelligence.venue.Venue;
import com.iqkv.docintelligence.venue.VenueMetadataChange;
import com.iqkv.docintelligence.venue.VenueShare;

/**
 * Static translation between {@link Venue} rows and the venue DTOs — both the admin
 * projection and the tenant-facing safe projection.
 */
public final class VenueDtoMapper {

  /**
   * Canonical metadata document used when a create request omits {@code metadata}.
   * Mirrors the column default so an inserted row is always valid JSONB.
   */
  private static final String DEFAULT_METADATA = "{\"_schema_version\":1}";

  private VenueDtoMapper() {
  }

  // ─── Admin projection ────────────────────────────────────────────────────

  /**
   * Full admin view — all fields including curation.
   */
  public static VenueDtos.VenueResponse toResponse(final Venue venue) {
    return new VenueDtos.VenueResponse(
        venue.getId(),
        venue.getName(),
        venue.getDescription(),
        venue.getAddress(),
        venue.getCity(),
        venue.getLocationLat(),
        venue.getLocationLng(),
        venue.getMetadata(),
        venue.getConfidence(),
        venue.getSource(),
        venue.getMasterVenueId(),
        venue.getCreatedBy(),
        venue.getVisibility(),
        venue.getCreatedAt(),
        venue.getUpdatedAt());
  }

  /**
   * List-item projection — narrower than {@link #toResponse(Venue)}; carries the resolved,
   * time-limited {@code primaryPhotoUrl} so lists and thumbnails can render the venue photo.
   */
  public static VenueDtos.VenueSummaryView toSummaryView(final Venue venue, final String primaryPhotoUrl) {
    return new VenueDtos.VenueSummaryView(
        venue.getId(),
        venue.getName(),
        venue.getCity(),
        venue.getLocationLat(),
        venue.getLocationLng(),
        primaryPhotoUrl,
        venue.getMasterVenueId(),
        venue.getCreatedAt(),
        venue.getUpdatedAt());
  }

  /**
   * Builds a new row from an admin create request, applying an id and the documented defaults.
   * The id is generated here because the schema has no database-side default.
   * {@code createdBy} is left {@code null} for admin-created records — the admin acts on behalf
   * of the tenant, not as a named user owner.
   */
  public static Venue toEntity(final VenueDtos.VenueWriteRequest request) {
    final Venue venue = new Venue();
    venue.setId(UUID.randomUUID());
    applyWrite(venue, request);
    return venue;
  }

  /**
   * Applies an admin full replace: every request field overwrites the current value, with
   * the documented defaults for the two optional curation fields.
   */
  public static void applyWrite(final Venue venue, final VenueDtos.VenueWriteRequest request) {
    venue.setName(request.name());
    venue.setDescription(request.description());
    venue.setAddress(request.address());
    venue.setCity(request.city());
    venue.setLocationLat(request.locationLat());
    venue.setLocationLng(request.locationLng());
    venue.setMetadata(request.metadata() != null ? request.metadata() : DEFAULT_METADATA);
    venue.setConfidence(request.confidence() != null ? request.confidence() : BigDecimal.ONE);
    venue.setSource(request.source());
    venue.setMasterVenueId(request.masterVenueId());
    venue.setVisibility(request.visibility() != null ? request.visibility() : Venue.VISIBILITY_PUBLIC);
  }

  /**
   * Applies an admin partial update: only non-null request fields overwrite the current value.
   */
  public static void applyPatch(final Venue venue, final VenueDtos.VenuePatchRequest request) {
    if (request.name() != null) {
      venue.setName(request.name());
    }
    if (request.description() != null) {
      venue.setDescription(request.description());
    }
    if (request.address() != null) {
      venue.setAddress(request.address());
    }
    if (request.city() != null) {
      venue.setCity(request.city());
    }
    if (request.locationLat() != null) {
      venue.setLocationLat(request.locationLat());
    }
    if (request.locationLng() != null) {
      venue.setLocationLng(request.locationLng());
    }
    if (request.metadata() != null) {
      venue.setMetadata(request.metadata());
    }
    if (request.confidence() != null) {
      venue.setConfidence(request.confidence());
    }
    if (request.source() != null) {
      venue.setSource(request.source());
    }
    if (request.masterVenueId() != null) {
      venue.setMasterVenueId(request.masterVenueId());
    }
    if (request.visibility() != null) {
      venue.setVisibility(request.visibility());
    }
  }

  // ─── Tenant safe projection ───────────────────────────────────────────────

  /**
   * Builds the tenant-facing safe projection — curation fields ({@code metadata},
   * {@code confidence}, {@code source}) are dropped; the optional {@code masterVenueId}
   * relation key and the resolved, time-limited {@code primaryPhotoUrl} are kept.
   * {@code visibility} is included so the owner can manage sharing state.
   */
  public static VenueDtos.VenuePublicResponse toPublicResponse(final Venue venue, final String primaryPhotoUrl) {
    return new VenueDtos.VenuePublicResponse(
        venue.getId(),
        venue.getName(),
        venue.getDescription(),
        venue.getAddress(),
        venue.getCity(),
        venue.getLocationLat(),
        venue.getLocationLng(),
        primaryPhotoUrl,
        venue.getMetadata(),
        venue.getMasterVenueId(),
        venue.getVisibility(),
        venue.getCreatedAt(),
        venue.getUpdatedAt());
  }

  /**
   * Narrows an admin semantic result to the tenant safe projection — curation fields
   * ({@code metadata}, {@code confidence}, {@code source}) are dropped; the resolved,
   * time-limited {@code primaryPhotoUrl} and the optional {@code masterVenueId} relation key
   * are kept.
   */
  public static VenueDtos.VenuePublicSemanticSearchResult toPublicSemanticResult(
      final VenueDtos.VenueSemanticSearchResult result) {
    return new VenueDtos.VenuePublicSemanticSearchResult(
        result.id(),
        result.name(),
        result.address(),
        result.city(),
        result.locationLat(),
        result.locationLng(),
        result.primaryPhotoUrl(),
        result.masterVenueId(),
        result.createdAt(),
        result.updatedAt(),
        result.similarity());
  }

  /**
   * Builds a new tenant venue row from a tenant write request, applying a generated id and
   * the caller's user id as the owner. Curation fields are intentionally left null here —
   * the service sets its defaults after calling this method.
   */
  public static Venue toPublicEntity(final VenueDtos.VenuePublicWriteRequest request,
                                     final UUID createdBy,
                                     final String defaultVisibility) {
    final Venue venue = new Venue();
    venue.setId(UUID.randomUUID());
    venue.setCreatedBy(createdBy);
    venue.setVisibility(request.visibility() != null ? request.visibility() : defaultVisibility);
    applyPublicWrite(venue, request);
    return venue;
  }

  /**
   * Applies a tenant full-replace: only the tenant-visible fields are overwritten; curation
   * fields ({@code metadata}, {@code confidence}, {@code source}) are left untouched so the
   * service can preserve the values it set on creation. {@code visibility} is updated when
   * present in the request.
   */
  public static void applyPublicWrite(final Venue venue, final VenueDtos.VenuePublicWriteRequest request) {
    venue.setName(request.name());
    venue.setDescription(request.description());
    venue.setAddress(request.address());
    venue.setCity(request.city());
    venue.setLocationLat(request.locationLat());
    venue.setLocationLng(request.locationLng());
    venue.setMasterVenueId(request.masterVenueId());
    if (request.visibility() != null) {
      venue.setVisibility(request.visibility());
    }
  }

  /**
   * Applies a tenant partial update: only non-null request fields are overwritten; curation
   * fields are never touched.
   */
  public static void applyPublicPatch(final Venue venue, final VenueDtos.VenuePublicPatchRequest request) {
    if (request.name() != null) {
      venue.setName(request.name());
    }
    if (request.description() != null) {
      venue.setDescription(request.description());
    }
    if (request.address() != null) {
      venue.setAddress(request.address());
    }
    if (request.city() != null) {
      venue.setCity(request.city());
    }
    if (request.locationLat() != null) {
      venue.setLocationLat(request.locationLat());
    }
    if (request.locationLng() != null) {
      venue.setLocationLng(request.locationLng());
    }
    if (request.masterVenueId() != null) {
      venue.setMasterVenueId(request.masterVenueId());
    }
    if (request.visibility() != null) {
      venue.setVisibility(request.visibility());
    }
  }

  /**
   * Translates a {@link VenueShare} row to its response DTO.
   */
  public static VenueDtos.VenueShareResponse toShareResponse(final VenueShare share) {
    return new VenueDtos.VenueShareResponse(
        share.getId(),
        share.getVenueId(),
        share.getSharedWithUserId(),
        share.getRole(),
        share.getGrantedBy(),
        share.getCreatedAt());
  }

  /**
   * Translates a {@link VenueMetadataChange} row to its response DTO. {@code oldValue} and
   * {@code newValue} stay as raw JSON strings — the metadata document is exposed the same way.
   */
  public static VenueDtos.VenueMetadataChangeResponse toMetadataChangeResponse(final VenueMetadataChange change) {
    return new VenueDtos.VenueMetadataChangeResponse(
        change.getId(),
        change.getVenueId(),
        change.getFieldGroup(),
        change.getFieldName(),
        change.getOldValue(),
        change.getNewValue(),
        change.getChangeSource(),
        change.getCreatedBy(),
        change.getCreatedAt());
  }
}
