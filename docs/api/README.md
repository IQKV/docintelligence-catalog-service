## 📜 API Documentation

Base path: `/api/v1/catalog`

All endpoints require a valid RS256 JWT issued by the IAM service unless marked as public.
The JWT must be passed as a `Bearer` token in the `Authorization` header.

---

### Ping (Reachability Probes)

| Method | Path           | Auth                 | Description                                                           |
| ------ | -------------- | -------------------- | --------------------------------------------------------------------- |
| `GET`  | `/ping`        | public               | Unauthenticated reachability probe — no JWT or tenant header required |
| `GET`  | `/tenant/ping` | JWT + `X-Tenant-ID`  | Tenant-scoped probe — echoes resolved tenant key                      |
| `GET`  | `/admin/ping`  | JWT `PLATFORM_ADMIN` | Admin probe — echoes caller's `user_id` claim                         |

`GET /ping` is suitable for infrastructure health checks and smoke tests that run before auth is available.

`GET /tenant/ping` verifies that tenant resolution (from `X-Tenant-ID` header or JWT `tenant_id` claim) is working correctly.

`GET /admin/ping` confirms the caller's JWT is decoded correctly and carries the `PLATFORM_ADMIN` authority.

---

### Master Venues (Tenant Surface)

Read-only access for tenant members (`MEMBER` authority). Tenant context is resolved from the `X-Tenant-ID` header or the JWT `tenant_id` claim before the request is handled.

Responses use the public projection: `confidence`, `source`, the raw `metadata` document and the asset provenance fields (`sourceUrl`, `provider`) are not exposed.

| Method | Path                         | Auth         | Description                                                                                                            |
| ------ | ---------------------------- | ------------ | ---------------------------------------------------------------------------------------------------------------------- |
| `GET`  | `/master-venues`             | JWT `MEMBER` | Search by keyword (`search`) and exact city (`city`), paginated via `limit` (default 20) and `offset`, ordered by name |
| `GET`  | `/master-venues/{id}`        | JWT `MEMBER` | Fetch a single master venue by UUID                                                                                    |
| `GET`  | `/master-venues/{id}/assets` | JWT `MEMBER` | List the venue assets ordered by `displayOrder`, without ingestion provenance                                          |
| `GET`  | `/master-venues/{id}/photos` | JWT `MEMBER` | List the `PHOTO` assets only — the subset the gallery renders                                                          |

Every master venue path answers `400` when the tenant ID cannot be resolved, `401` for a missing or invalid JWT, and `403` when the caller lacks the `MEMBER` authority. The paths carrying an `{id}` additionally answer `404` when the venue does not exist.

---

### Master Venues (Admin Surface)

Full CRUD plus asset reads for platform administrators (`PLATFORM_ADMIN` authority). The `/admin/**` prefix is enforced by `SecurityConfig` and needs no tenant context, because master venues are platform-owned reference data in the `public` schema.

Responses use the admin projection, which includes `confidence`, `source`, the raw `metadata` document and the asset provenance fields (`sourceUrl`, `provider`).

| Method   | Path                               | Auth                 | Description                                                                |
| -------- | ---------------------------------- | -------------------- | -------------------------------------------------------------------------- |
| `GET`    | `/admin/master-venues`             | JWT `PLATFORM_ADMIN` | Search across the whole catalog, paginated                                 |
| `GET`    | `/admin/master-venues/{id}`        | JWT `PLATFORM_ADMIN` | Fetch a single master venue by UUID                                        |
| `GET`    | `/admin/master-venues/{id}/assets` | JWT `PLATFORM_ADMIN` | List the venue assets ordered by `displayOrder`, with ingestion provenance |
| `GET`    | `/admin/master-venues/{id}/photos` | JWT `PLATFORM_ADMIN` | List the `PHOTO` assets only                                               |
| `POST`   | `/admin/master-venues`             | JWT `PLATFORM_ADMIN` | Create a master venue; returns `201` with the created resource             |
| `PUT`    | `/admin/master-venues/{id}`        | JWT `PLATFORM_ADMIN` | Replace a master venue in full                                             |
| `PATCH`  | `/admin/master-venues/{id}`        | JWT `PLATFORM_ADMIN` | Partially update a master venue; omitted fields keep their current value   |
| `DELETE` | `/admin/master-venues/{id}`        | JWT `PLATFORM_ADMIN` | Delete a master venue; returns `204`                                       |
| `DELETE` | `/admin/master-venues`             | JWT `PLATFORM_ADMIN` | Bulk delete master venues by id; idempotent, returns `204`                 |

On creation, omitted `metadata` falls back to the canonical empty document and omitted `confidence` to `1.0`. Deleting a venue removes its aliases and external provider records through the database cascade. `DELETE /admin/master-venues` accepts a JSON body of `{"ids": [uuid, ...]}` (1–100 ids) and removes every matching venue in one transaction; ids that match no venue are silently ignored, so the request can be retried safely, and empty or oversized id lists are rejected with `400`.

---

### Venues (Tenant Surface)

Read access to the tenant's own venue records for tenant members (`MEMBER`, `TENANT_OWNER` or `ADMIN` authority). Tenant context is resolved from the `X-Tenant-ID` header or the JWT `tenant_id` claim; rows are isolated by tenant schema, so a caller sees only their tenant's venues.

Responses use the safe projection: `confidence` and `source` are not exposed; `metadata` is included so tenants can read and edit their own venue metadata document; `primaryPhotoUrl` carries a time-limited presigned URL for the venue's primary photo when one exists; the optional `masterVenueId` relation key is kept.

| Method | Path                                    | Auth                                | Description                                                                                                                                                    |
| ------ | --------------------------------------- | ----------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `GET`  | `/venues`                               | JWT `MEMBER`/`TENANT_OWNER`/`ADMIN` | Search by keyword (`search`) and exact city (`city`); optional sort by name via `sortBy`/`sortDir`; paginated via `limit` (default 20) and `offset`            |
| `GET`  | `/venues/{id}`                          | JWT `MEMBER`/`TENANT_OWNER`/`ADMIN` | Fetch a single tenant venue by UUID                                                                                                                            |
| `GET`  | `/venues/search/semantic`               | JWT `MEMBER`/`TENANT_OWNER`/`ADMIN` | AI semantic search — query planner extracts hard filters, ranks embedded venues by cosine similarity; optional explicit `city` override; `limit` capped at 100 |
| `GET`  | `/venues/{id}/metadata/{field}/history` | JWT `MEMBER`/`TENANT_OWNER`/`ADMIN` | Append-only change history of one metadata item field, most recent change first                                                                                |

Omitting `sortBy` returns venues ordered by most recently added. Every venue path answers `400` when the tenant ID cannot be resolved, `401` for a missing or invalid JWT, `403` when the caller lacks the required authority, and `404` when the venue does not exist in the tenant schema.

`GET /venues/{id}/metadata/{field}/history` returns the recorded changes for one `metadata.items` field (matched by its `field` name), most recent change first, as `{"items": [...]}`. Each entry carries `id`, `venueId`, `fieldGroup`, `fieldName`, the `oldValue` and `newValue` raw JSON of the field — kept as strings like the document itself, so `oldValue` is `null` on a first set and `newValue` is `null` when the field was cleared — `changeSource` (`MANUAL` for catalog edits, `IMPORT` for values set by the import pipeline), the `createdBy` user id and `createdAt`. History is appended when the metadata document is replaced via `PATCH /venues/{id}/metadata`; the author comes from the JWT `user_id` claim, never the request body, and platform-admin metadata writes are not recorded.

### Venues (Write Surface — Tenant Owner / Admin)

Write endpoints for the tenant's own venue records. Require `TENANT_OWNER` or `ADMIN` authority. Curation fields (`confidence`, `source`) are never accepted or returned; `metadata` is managed separately via the metadata PATCH endpoint.

| Method   | Path                    | Auth                       | Description                                                                                |
| -------- | ----------------------- | -------------------------- | ------------------------------------------------------------------------------------------ |
| `POST`   | `/venues`               | JWT `TENANT_OWNER`/`ADMIN` | Create a venue; curation fields initialised to safe defaults; returns `201`                |
| `PUT`    | `/venues/{id}`          | JWT `TENANT_OWNER`/`ADMIN` | Full replace of tenant-visible fields; curation fields untouched; returns `404` if missing |
| `PATCH`  | `/venues/{id}`          | JWT `TENANT_OWNER`/`ADMIN` | Partial update — only non-null fields overwritten; curation fields never modified          |
| `PATCH`  | `/venues/{id}/metadata` | JWT `TENANT_OWNER`/`ADMIN` | Replace the full metadata document string; all other fields left untouched                 |
| `DELETE` | `/venues/{id}`          | JWT `TENANT_OWNER`/`ADMIN` | Permanently delete the venue; returns `204`                                                |
| `DELETE` | `/venues`               | JWT `TENANT_OWNER`/`ADMIN` | Bulk delete up to 100 venues (JSON body `{"ids":[...]}`); idempotent; returns `204`        |

`PATCH /venues/{id}/metadata` accepts `{"metadata": "<full MetadataDocument JSON string>"}`. The client always sends the complete document — no delta merge is performed. `DELETE /venues` silently ignores ids that match no venue; empty or oversized id lists return `400`.

### Venue Assets (Tenant Surface)

Two-phase presigned upload for venue photos and attachments, plus list, detail, and delete. Upload initiation and reads require `TENANT_OWNER` or `MEMBER`; delete requires `TENANT_OWNER` or `ADMIN`. Assets are nested under their owning venue.

**Upload flow:**

1. `POST /venues/{venueId}/assets/initiate` — declare `fileName`, `contentType` and `sizeBytes`; the service validates against the upload policy, mints a tenant-scoped object key and a presigned S3 `PUT` URL, and returns `assetId` + `objectKey`. No row is persisted yet.
2. Upload the file directly to MinIO using the presigned `PUT` URL.
3. `POST /venues/{venueId}/assets/{id}/confirm` — send `objectKey`, `fileName`, and taxonomy fields (`assetType`, `photoCategory`, `displayOrder`, `label`). The service validates key ownership, calls `statObject` to confirm the object exists, reads actual size and content type from storage, and persists the asset row.

| Method   | Path                                        | Auth                        | Description                                                                                                                                                         |
| -------- | ------------------------------------------- | --------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `POST`   | `/venues/{venueId}/assets/initiate`         | JWT `TENANT_OWNER`/`MEMBER` | Mint a presigned `PUT` URL; returns `assetId`, `objectKey`, `presignedUploadUrl`, `expiresInMinutes`                                                                |
| `POST`   | `/venues/{venueId}/assets/{id}/confirm`     | JWT `TENANT_OWNER`/`MEMBER` | Confirm object in storage; persist asset metadata; returns `400` on key mismatch or missing object                                                                  |
| `GET`    | `/venues/{venueId}/assets`                  | JWT `TENANT_OWNER`/`MEMBER` | List all assets of the venue ordered by `displayOrder`                                                                                                              |
| `GET`    | `/venues/{venueId}/assets/photos`           | JWT `TENANT_OWNER`/`MEMBER` | List only `PHOTO` assets for gallery use, ordered by `displayOrder`                                                                                                 |
| `GET`    | `/venues/{venueId}/assets/{id}`             | JWT `TENANT_OWNER`/`MEMBER` | Fetch a single asset; returns `404` when the venue or asset is not found or not owned by that venue                                                                 |
| `GET`    | `/venues/{venueId}/assets/{id}/preview-url` | JWT `TENANT_OWNER`/`MEMBER` | Mint a short-lived presigned `GET` URL for the stored object (images and PDFs alike); returns `404` when the venue or asset is not found or not owned by that venue |
| `DELETE` | `/venues/{venueId}/assets/{id}`             | JWT `TENANT_OWNER`/`ADMIN`  | Delete asset row and remove object from storage (best-effort); returns `204`; returns `404` if not found                                                            |

Storage removal on delete is best-effort: a MinIO failure is logged but does not prevent the row from being deleted.

---

### Venue Asset Import (Tenant Surface)

Venue-less asset import — upload a document (PDF/CSV/image) and let `docintelligence-catalog-processing-worker` derive the venue record from it. There is no owning venue in the path because none exists yet. Requires `TENANT_OWNER` or `MEMBER` authority; the object key is tenant-scoped.

| Method | Path                         | Auth                        | Description                                                                                           |
| ------ | ---------------------------- | --------------------------- | ----------------------------------------------------------------------------------------------------- |
| `POST` | `/venue-assets/initiate`     | JWT `TENANT_OWNER`/`MEMBER` | Mint a presigned `PUT` URL; returns `assetId`, `objectKey`, `presignedUploadUrl`, `expiresInMinutes`  |
| `POST` | `/venue-assets/{id}/confirm` | JWT `TENANT_OWNER`/`MEMBER` | Confirm object in storage; persist the asset with a `null` venue and status `UPLOADED` for the worker |
| `GET`  | `/venue-assets/{id}`         | JWT `TENANT_OWNER`/`MEMBER` | Poll the asset and its processing status — see the status lifecycle below                             |

A confirmed import carries the processing status `UPLOADED`, then `PARSING`, and finally `EXTRACTED` (the derived venue is linked — see `venueId`) or `FAILED` (see `failureReason`). `initiate` answers `400` for an unsupported content type or an oversized file; `confirm` answers `400` on an object key mismatch or a missing storage object; `{id}` answers `404` when the asset does not exist.

---

### Venue Enrichment (Tenant Surface)

AI-assisted single-field extraction — the tenant UI "fill from source" flow. Requires `TENANT_OWNER` or `MEMBER` authority; tenant context is resolved from the `X-Tenant-ID` header or the JWT `tenant_id` claim. The tenant picks one concrete `metadata.items` row plus one preloaded source document, and the endpoint returns the value found for that field. It degrades gracefully: when the chat model is unreachable, the AI feature flag is off, or the source holds no value for the field, it still returns `200` with `found=false`.

| Method | Path                                   | Auth                        | Description                                                                                                                                                                                        |
| ------ | -------------------------------------- | --------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `POST` | `/venues/{venueId}/enrichment/extract` | JWT `TENANT_OWNER`/`MEMBER` | Extract one `group`/`field` value from the chosen `sourceTextId`, constrained to the field's `valueType`/`allowedValues`; returns the extracted `value` plus verbatim `evidence`, or `found=false` |

The chosen `sourceTextId` must belong to the venue — the row is resolved from the venue's own text-content rows. Applying an extracted value is done through `PATCH /venues/{venueId}/metadata`, not through this surface. The path answers `400` on validation failure, `401` for a missing or invalid JWT, `403` when the caller lacks the required authority, and `404` when the venue does not exist in the tenant schema.

---

### Venue Ask (Tenant Surface)

Retrieval-augmented question answering over the tenant's own venue data — the answer is returned together with the source chunks it was grounded in, so the UI can show citations. Requires `TENANT_OWNER` or `MEMBER` authority; tenant context is resolved from the `X-Tenant-ID` header or the JWT `tenant_id` claim. When the AI feature is off or the model is unreachable, the surface degrades to `answered=false` (with any sources found) rather than failing.

| Method | Path                        | Auth                        | Description                                                                                                                                                                               |
| ------ | --------------------------- | --------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `POST` | `/venues/{venueId}/ask`     | JWT `TENANT_OWNER`/`MEMBER` | Answer a natural-language question grounded in one venue's profile, source text chunks and assets; returns the answer with `sources`                                                      |
| `GET`  | `/venues/{venueId}/context` | JWT `TENANT_OWNER`/`MEMBER` | Return the venue's retrieved context — profile, source chunks and assets — without any model call                                                                                         |
| `POST` | `/venues/ask`               | JWT `TENANT_OWNER`/`MEMBER` | Answer a question grounded in the ranked list of venues; the query is planned into hard filters plus a residual vector query, and the reply carries the ranked venues and applied filters |

Each cited source carries `sourceTextId`, `assetId`, `label`, verbatim `snippet`, `page` (1-based; `null` when the source has no pages) and `similarity`. The ask paths answer `400` on an empty question, a prompt-injection rejection or an unresolvable tenant, `401` for a missing or invalid JWT, `403` when the caller lacks the required authority, and `404` when the venue does not exist.

---

### Venue Chat (Tenant Surface)

Conversational chat grounded in the tenant's own venue catalogue. Requires `TENANT_OWNER` or `MEMBER` authority; tenant context is resolved from the `X-Tenant-ID` header or the JWT `tenant_id` claim, so sessions and messages live in the caller's `t_{tenantKey}` schema and are owned by the authenticated user — another user's session resolves to `404`.

The routes mirror the AI chat client contract (`POST`, `GET /sessions`, `GET /sessions/{sessionId}/messages`, `DELETE /sessions/{sessionId}`), so a chat client can point at this service by swapping the endpoint base only.

| Method   | Path                                  | Auth                        | Description                                                                                                                                                                                                    |
| -------- | ------------------------------------- | --------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `POST`   | `/chat`                               | JWT `TENANT_OWNER`/`MEMBER` | Send one message and return the reply; a null `sessionId` starts a session, otherwise the owned session is resumed; an optional `venueId` grounds the turn in one venue and returns the source chunks it cited |
| `GET`    | `/chat/sessions`                      | JWT `TENANT_OWNER`/`MEMBER` | List the caller's own sessions, most recently updated first; paginated via `limit` (default 20) and `offset`                                                                                                   |
| `GET`    | `/chat/sessions/{sessionId}/messages` | JWT `TENANT_OWNER`/`MEMBER` | List an owned session's messages, oldest first; paginated via `limit` (default 50) and `offset`                                                                                                                |
| `DELETE` | `/chat/sessions/{sessionId}`          | JWT `TENANT_OWNER`/`MEMBER` | Delete an owned session together with its messages; returns `204`                                                                                                                                              |

`POST /chat` takes `sessionId?`, `venueId?`, `content`, `model?` and `persona?`. A blank `persona` resolves server-side to the configured default overlay (`iqkv.catalog.venue-ask.default-persona`, pinned to `compliance` for MVP); an unknown key falls back to the base assistant. The persona names a key configured on the server — client input never reaches the system message.

A catalogue-grounded reply (no `venueId`) cites nothing. A venue-grounded reply carries the source chunks it used in `sources` — each with `sourceTextId`, `assetId`, `label`, verbatim `snippet`, `page` (1-based; `null` when the source has no pages) and `similarity`. The same `sources` are persisted on the assistant message, so citations survive a reload. When the AI feature is off or the model is unreachable the endpoint returns `200` with a canned reply rather than failing.

Chat paths answer `400` on an empty message, a prompt-injection rejection or an unresolvable tenant, `401` for a missing or invalid JWT, `403` when the caller lacks the required authority, and `404` when the session does not exist or is not owned by the caller.

---

### Venue Text Contents (Tenant Surface)

Raw or markdown text chunks extracted from venue source documents. Reads are open to `MEMBER`, `TENANT_OWNER` and `ADMIN`; writes require `TENANT_OWNER` or `ADMIN`. Tenant context is resolved from the `X-Tenant-ID` header or the JWT `tenant_id` claim.

| Method   | Path                                   | Auth                                | Description                                                                                                                                      |
| -------- | -------------------------------------- | ----------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------ |
| `GET`    | `/venue-text-contents`                 | JWT `MEMBER`/`TENANT_OWNER`/`ADMIN` | Keyword search over `content`, optionally filtered by `venueId`, paginated via `limit` (default 20) and `offset`, newest first                   |
| `GET`    | `/venue-text-contents/venue/{venueId}` | JWT `MEMBER`/`TENANT_OWNER`/`ADMIN` | List all rows linked to the given venue, oldest first                                                                                            |
| `GET`    | `/venue-text-contents/{id}`            | JWT `MEMBER`/`TENANT_OWNER`/`ADMIN` | Fetch a single row; returns `404` when it does not exist                                                                                         |
| `GET`    | `/venue-text-contents/search/semantic` | JWT `MEMBER`/`TENANT_OWNER`/`ADMIN` | Semantic search — embeds the query (`q`) and ranks embedded rows by cosine similarity; optional `venueId` filter, `limit` capped at 100          |
| `POST`   | `/venue-text-contents`                 | JWT `TENANT_OWNER`/`ADMIN`          | Create a row from `{venueId?, sourceAssetId?, content}`; `venueId` is optional — a row may be created before its venue is derived; returns `201` |
| `PATCH`  | `/venue-text-contents/{id}`            | JWT `TENANT_OWNER`/`ADMIN`          | Update `content`; only non-null fields are overwritten; returns `404` when the row does not exist                                                |
| `POST`   | `/venue-text-contents/{id}/link`       | JWT `TENANT_OWNER`/`ADMIN`          | Set `venueId` on a row that was created before the venue was derived; returns `404` when the row does not exist                                  |
| `DELETE` | `/venue-text-contents/{id}`            | JWT `TENANT_OWNER`/`ADMIN`          | Permanently delete the row; returns `204`; returns `404` when the row does not exist                                                             |

Text-content paths answer `400` when the tenant ID cannot be resolved, `401` for a missing or invalid JWT, and `403` when the caller lacks the required authority.

---

### Venue Smart Notes (Tenant Surface)

User-authored sticky notes attached to a venue (Google Keep-style): title, HTML content, background colour, `text[]` tags, author, optional asset link, sort order and pin flag. Reads and creates are open to `MEMBER`, `TENANT_OWNER` and `ADMIN`; edits, deletes and pin toggles require `TENANT_OWNER` or `ADMIN`. The author is recorded from the JWT `user_id` claim at create time and is never taken from the request body. Tenant context is resolved from the `X-Tenant-ID` header or the JWT `tenant_id` claim.

| Method   | Path                                       | Auth                                | Description                                                                                                                                    |
| -------- | ------------------------------------------ | ----------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------- |
| `GET`    | `/venue-smart-notes/venue/{venueId}`       | JWT `MEMBER`/`TENANT_OWNER`/`ADMIN` | List notes for a venue, ordered by `sortOrder` then `createdAt` (`direction` param: `ASC`/`DESC`); optional `pinned` filter                    |
| `GET`    | `/venue-smart-notes/venue/{venueId}/count` | JWT `MEMBER`/`TENANT_OWNER`/`ADMIN` | Count notes for a venue                                                                                                                        |
| `GET`    | `/venue-smart-notes/{id}`                  | JWT `MEMBER`/`TENANT_OWNER`/`ADMIN` | Fetch a single note; returns `404` when it does not exist                                                                                      |
| `GET`    | `/venue-smart-notes/{id}/asset`            | JWT `MEMBER`/`TENANT_OWNER`/`ADMIN` | Load the venue asset linked to the note; returns `404` when the note has no linked asset                                                       |
| `POST`   | `/venue-smart-notes`                       | JWT `MEMBER`/`TENANT_OWNER`/`ADMIN` | Create a note from `{venueId, title?, content?, color?, tags?, linkedAssetId?, sortOrder?, pinned?}`; author from JWT `user_id`; returns `201` |
| `PATCH`  | `/venue-smart-notes/{id}`                  | JWT `TENANT_OWNER`/`ADMIN`          | Update title/content/color/tags/linkedAssetId/sortOrder/pinned; only non-null fields are overwritten                                           |
| `PUT`    | `/venue-smart-notes/{id}/pinned`           | JWT `TENANT_OWNER`/`ADMIN`          | Pin or unpin a note in a single call from `{pinned: true/false}`                                                                               |
| `DELETE` | `/venue-smart-notes/{id}`                  | JWT `TENANT_OWNER`/`ADMIN`          | Permanently delete the note; returns `204`; returns `404` when the row does not exist                                                          |

Smart-note paths answer `400` when the tenant ID cannot be resolved, `401` for a missing or invalid JWT, and `403` when the caller lacks the required authority.

---

### Venues (Admin Surface)

Full CRUD over tenant venue records for platform administrators (`PLATFORM_ADMIN` authority). Each request is scoped to the tenant named in the `{tenantKey}` path variable — the controller sets the tenant context from it, so the query runs against that tenant's `t_{tenantKey}` schema. The path is under `/admin/`, so it needs no `X-Tenant-ID` header.

| Method   | Path                                                      | Auth                 | Description                                                                                                   |
| -------- | --------------------------------------------------------- | -------------------- | ------------------------------------------------------------------------------------------------------------- |
| `GET`    | `/admin/{tenantKey}/venues`                               | JWT `PLATFORM_ADMIN` | Search by keyword (`search`) and exact city (`city`), paginated via `limit` (default 20) and `offset`         |
| `GET`    | `/admin/{tenantKey}/venues/search/semantic`               | JWT `PLATFORM_ADMIN` | Semantic (vector) search — AI query planner extracts hard filters, ranks embedded venues by cosine similarity |
| `GET`    | `/admin/{tenantKey}/venues/{id}`                          | JWT `PLATFORM_ADMIN` | Fetch a single tenant venue by UUID                                                                           |
| `GET`    | `/admin/{tenantKey}/venues/{id}/metadata/{field}/history` | JWT `PLATFORM_ADMIN` | Append-only change history of one metadata item field, most recent change first                               |
| `POST`   | `/admin/{tenantKey}/venues`                               | JWT `PLATFORM_ADMIN` | Create a tenant venue; returns `201`                                                                          |
| `PUT`    | `/admin/{tenantKey}/venues/{id}`                          | JWT `PLATFORM_ADMIN` | Replace a tenant venue in full                                                                                |
| `PATCH`  | `/admin/{tenantKey}/venues/{id}`                          | JWT `PLATFORM_ADMIN` | Partially update a tenant venue; omitted fields keep their current value                                      |
| `DELETE` | `/admin/{tenantKey}/venues/{id}`                          | JWT `PLATFORM_ADMIN` | Delete a tenant venue; returns `204`                                                                          |

`POST` and `PUT` take a write payload of `name`, `address`, `city`, `locationLat`, `locationLng`, `metadata`, `confidence`, `source` and the optional `masterVenueId` relation key. `PATCH` takes the same shape with every field optional — a `null` field means "leave unchanged", so a field (including `masterVenueId`) can be set but not cleared via PATCH. Omitted `metadata` defaults to the canonical empty document and omitted `confidence` to `1.0`. Paths carrying an `{id}` answer `404` when the venue does not exist in that tenant schema. `GET .../search/semantic` runs an AI query planner that extracts hard filters (city, venue type, capacity, catering, amenities, accessibility) and ranks the embedded venues by cosine similarity using the per-tenant pgvector index; only venues already carrying an embedding are considered, and a disabled or unreachable planner falls back to embedding the raw query with no filters. An optional explicit `city` parameter overrides the city the planner extracts; `limit` defaults to 20 and is capped at 100.

---

### Venue Assets (Admin Surface)

Mirror of the tenant venue asset surface on behalf of the tenant named in the `{tenantKey}` path variable. Requires `PLATFORM_ADMIN` authority; the controller scopes each request to that tenant's schema and records the calling administrator's `user_id` as `uploadedBy`.

| Method   | Path                                                          | Auth                 | Description                                                                                              |
| -------- | ------------------------------------------------------------- | -------------------- | -------------------------------------------------------------------------------------------------------- |
| `POST`   | `/admin/{tenantKey}/venues/{venueId}/assets/initiate`         | JWT `PLATFORM_ADMIN` | Mint a presigned `PUT` URL; returns `assetId`, `objectKey`, `presignedUploadUrl`, `expiresInMinutes`     |
| `POST`   | `/admin/{tenantKey}/venues/{venueId}/assets/{id}/confirm`     | JWT `PLATFORM_ADMIN` | Confirm object in storage; persist asset metadata; returns `400` on key mismatch or missing object       |
| `GET`    | `/admin/{tenantKey}/venues/{venueId}/assets`                  | JWT `PLATFORM_ADMIN` | List all assets of the venue ordered by `displayOrder`                                                   |
| `GET`    | `/admin/{tenantKey}/venues/{venueId}/assets/photos`           | JWT `PLATFORM_ADMIN` | List only `PHOTO` assets for gallery use, ordered by `displayOrder`                                      |
| `GET`    | `/admin/{tenantKey}/venues/{venueId}/assets/{id}`             | JWT `PLATFORM_ADMIN` | Fetch a single asset; returns `404` when the venue or asset is not found or not owned by that venue      |
| `GET`    | `/admin/{tenantKey}/venues/{venueId}/assets/{id}/preview-url` | JWT `PLATFORM_ADMIN` | Mint a short-lived presigned `GET` URL for the stored object (images and PDFs alike)                     |
| `DELETE` | `/admin/{tenantKey}/venues/{venueId}/assets/{id}`             | JWT `PLATFORM_ADMIN` | Delete asset row and remove object from storage (best-effort); returns `204`; returns `404` if not found |

---

### Venue Asset Import (Admin Surface)

Mirror of the venue-less import surface, scoped to the tenant named in the `{tenantKey}` path variable. Requires `PLATFORM_ADMIN` authority. `confirm` persists the asset with a `null` venue and status `UPLOADED` for the processing worker to derive the venue.

| Method | Path                                           | Auth                 | Description                                                                                          |
| ------ | ---------------------------------------------- | -------------------- | ---------------------------------------------------------------------------------------------------- |
| `POST` | `/admin/{tenantKey}/venue-assets/initiate`     | JWT `PLATFORM_ADMIN` | Mint a presigned `PUT` URL; returns `assetId`, `objectKey`, `presignedUploadUrl`, `expiresInMinutes` |
| `POST` | `/admin/{tenantKey}/venue-assets/{id}/confirm` | JWT `PLATFORM_ADMIN` | Confirm object in storage; persist the asset with a `null` venue and status `UPLOADED`               |
| `GET`  | `/admin/{tenantKey}/venue-assets/{id}`         | JWT `PLATFORM_ADMIN` | Poll the asset and its processing status (`UPLOADED` → `PARSING` → `EXTRACTED` / `FAILED`)           |

---

### Venue Text Contents (Admin Surface)

Mirror of the tenant text-content surface, scoped to the tenant named in the `{tenantKey}` path variable. Requires `PLATFORM_ADMIN` authority.

| Method   | Path                                                     | Auth                 | Description                                                                                     |
| -------- | -------------------------------------------------------- | -------------------- | ----------------------------------------------------------------------------------------------- |
| `GET`    | `/admin/{tenantKey}/venue-text-contents`                 | JWT `PLATFORM_ADMIN` | Keyword search over `content`, optionally filtered by `venueId`, paginated via `limit`/`offset` |
| `GET`    | `/admin/{tenantKey}/venue-text-contents/venue/{venueId}` | JWT `PLATFORM_ADMIN` | List all rows linked to the given venue, oldest first                                           |
| `GET`    | `/admin/{tenantKey}/venue-text-contents/{id}`            | JWT `PLATFORM_ADMIN` | Fetch a single row; returns `404` when it does not exist                                        |
| `GET`    | `/admin/{tenantKey}/venue-text-contents/search/semantic` | JWT `PLATFORM_ADMIN` | Semantic search — embeds the query (`q`) and ranks embedded rows by cosine similarity           |
| `POST`   | `/admin/{tenantKey}/venue-text-contents`                 | JWT `PLATFORM_ADMIN` | Create a row from `{venueId?, sourceAssetId?, content}`; returns `201`                          |
| `PATCH`  | `/admin/{tenantKey}/venue-text-contents/{id}`            | JWT `PLATFORM_ADMIN` | Update `content`; returns `404` when the row does not exist                                     |
| `POST`   | `/admin/{tenantKey}/venue-text-contents/{id}/link`       | JWT `PLATFORM_ADMIN` | Set `venueId` on a venue-less row; returns `404` when the row does not exist                    |
| `DELETE` | `/admin/{tenantKey}/venue-text-contents/{id}`            | JWT `PLATFORM_ADMIN` | Permanently delete the row; returns `204`; returns `404` when the row does not exist            |

---

### Venue Smart Notes (Admin Surface)

Mirror of the tenant smart-note surface, scoped to the tenant named in the `{tenantKey}` path variable. Requires `PLATFORM_ADMIN` authority.

| Method   | Path                                                   | Auth                 | Description                                                                                                   |
| -------- | ------------------------------------------------------ | -------------------- | ------------------------------------------------------------------------------------------------------------- |
| `GET`    | `/admin/{tenantKey}/venue-smart-notes/venue/{venueId}` | JWT `PLATFORM_ADMIN` | List notes for a venue, ordered by `sortOrder` then `createdAt` (`direction` param); optional `pinned` filter |
| `GET`    | `/admin/{tenantKey}/venue-smart-notes/{id}`            | JWT `PLATFORM_ADMIN` | Fetch a single note; returns `404` when it does not exist                                                     |
| `GET`    | `/admin/{tenantKey}/venue-smart-notes/{id}/asset`      | JWT `PLATFORM_ADMIN` | Load the venue asset linked to the note; returns `404` when the note has no linked asset                      |
| `POST`   | `/admin/{tenantKey}/venue-smart-notes`                 | JWT `PLATFORM_ADMIN` | Create a note; author from the admin's JWT `user_id`; returns `201`                                           |
| `PATCH`  | `/admin/{tenantKey}/venue-smart-notes/{id}`            | JWT `PLATFORM_ADMIN` | Update title/content/color/tags/linkedAssetId/sortOrder/pinned; only non-null fields are overwritten          |
| `PUT`    | `/admin/{tenantKey}/venue-smart-notes/{id}/pinned`     | JWT `PLATFORM_ADMIN` | Pin or unpin a note in a single call                                                                          |
| `DELETE` | `/admin/{tenantKey}/venue-smart-notes/{id}`            | JWT `PLATFORM_ADMIN` | Permanently delete the note; returns `204`; returns `404` when the row does not exist                         |

---

### Error Responses

All errors follow RFC 7807 `ProblemDetail` format:

```json
{
    "type": "about:blank",
    "title": "Validation Failed",
    "status": 400,
    "detail": "Request validation failed",
    "instance": "/api/v1/catalog/ping",
    "correlationId": "abc12345",
    "requestId": "req-a1b2c3d4"
}
```

| Status | When                                                       |
| ------ | ---------------------------------------------------------- |
| 400    | Validation failure, or a tenant ID that cannot be resolved |
| 401    | Missing or invalid JWT                                     |
| 403    | Insufficient authority (e.g. accessing admin endpoints)    |
| 404    | Referenced master venue not found                          |
| 500    | Unexpected internal error                                  |

---

### Interactive Documentation

Swagger UI is available at `http://localhost:8080/swagger-ui.html` when running locally.
The Gateway aggregates the Catalog Service spec at `/api/v1/catalog/api-docs`.

> Auth legend: `public` = no token required; `JWT` = valid Bearer token; `JWT MEMBER` = JWT with tenant member authority; `JWT PLATFORM_ADMIN` = JWT with platform administrator authority.
