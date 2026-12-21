/**
 * Tenant venue admin feature slice.
 *
 * <p>Platform-admin ({@code PLATFORM_ADMIN}) full CRUD over tenant venue records. The
 * {@link com.iqkv.docintelligence.catalogservice.venue.AdminVenueRestResource} scopes each
 * request to a tenant via the {@code {tenantKey}} path variable, setting
 * {@code TenantContext} manually so the {@code MyBatisSchemaInterceptor} routes queries to the
 * {@code t_{tenantKey}} schema. The {@code Venue} domain model and {@code VenueMapper} live in
 * the shared {@code com.iqkv:docintelligence-venue} artifact; this slice holds the HTTP surface,
 * the service contract and its implementation, and the DTOs.
 *
 * <p>Venue assets — a venue's photos and attachments — are a sub-resource of the venue, served by
 * {@link com.iqkv.docintelligence.catalogservice.venue.VenueAssetRestResource} nested under
 * {@code /api/v1/catalog/venues/{venueId}/assets} (and its platform-admin mirror
 * {@link com.iqkv.docintelligence.catalogservice.venue.AdminVenueAssetRestResource}). They use the
 * same tenant scoping and the two-phase presigned upload flow. The {@code VenueAsset} domain model
 * and {@code VenueAssetMapper} live in the shared artifact too.
 *
 * <p>Venue smart notes — user-authored sticky notes attached to a venue (Google Keep-style, with
 * title, HTML content, colour, tags, author, optional asset link, sort order and pin flag) — are
 * served by {@link com.iqkv.docintelligence.catalogservice.venue.VenueSmartNoteRestResource}
 * (tenant) and {@link com.iqkv.docintelligence.catalogservice.venue.AdminVenueSmartNoteRestResource}
 * (admin). Reads and creates are open to any tenant member; edits and deletes require
 * {@code TENANT_OWNER} or {@code ADMIN} on the tenant side, {@code PLATFORM_ADMIN} on the admin
 * side. The {@code VenueSmartNote} model and {@code VenueSmartNoteMapper} live in the shared
 * artifact.
 */

package com.iqkv.docintelligence.catalogservice.venue;
