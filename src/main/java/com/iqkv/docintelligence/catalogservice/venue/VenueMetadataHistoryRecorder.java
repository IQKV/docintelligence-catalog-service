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

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import com.iqkv.docintelligence.venue.VenueMetadataChange;
import com.iqkv.docintelligence.venue.VenueMetadataChangeMapper;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Appends per-field provenance rows for an edit of a venue's {@code metadata} document.
 *
 * <p>{@code venues.metadata} is a single JSONB document replaced whole, so this diffs the
 * {@code items[]} array of the previous and the incoming document, keyed by the
 * {@code {group, field}} pair the metadata schema uses, and inserts one {@link VenueMetadataChange}
 * per field whose value changed: added ({@code oldValue} null), modified, or removed
 * ({@code newValue} null). Unchanged items and non-item keys ({@code _schema_version}) produce no
 * row. Values are compared as parsed JSON, so whitespace and key order do not register a change.
 *
 * <p>Every row is {@link VenueMetadataChange#SOURCE_MANUAL} — the catalog service has no other
 * producer. A {@code null} author (the platform-admin surface) records nothing, because
 * {@code created_by} is required. Runs in the caller's transaction, so a rolled-back update leaves
 * no history behind.
 */
@Component
class VenueMetadataHistoryRecorder {

  private final VenueMetadataChangeMapper mapper;
  private final JsonMapper jsonMapper;

  VenueMetadataHistoryRecorder(final VenueMetadataChangeMapper mapper, final JsonMapper jsonMapper) {
    this.mapper = mapper;
    this.jsonMapper = jsonMapper;
  }

  /**
   * Records the field-level changes between two metadata documents for one venue. A no-op when the
   * author is {@code null} or the two documents carry the same item values.
   *
   * @param venueId     the venue whose metadata was edited
   * @param oldMetadata the document before the edit; nullable
   * @param newMetadata the document after the edit; nullable
   * @param authorId    the editing user, taken from the JWT; {@code null} for the platform-admin
   *                    surface
   */
  void record(final UUID venueId, final String oldMetadata, final String newMetadata,
              final UUID authorId) {
    if (authorId == null) {
      return;
    }
    final Map<ItemKey, JsonNode> before = itemsByKey(oldMetadata);
    final Map<ItemKey, JsonNode> after = itemsByKey(newMetadata);
    final Set<ItemKey> keys = new LinkedHashSet<>(before.keySet());
    keys.addAll(after.keySet());
    for (final ItemKey key : keys) {
      final JsonNode oldValue = before.get(key);
      final JsonNode newValue = after.get(key);
      if (!Objects.equals(oldValue, newValue)) {
        insert(venueId, authorId, key, oldValue, newValue);
      }
    }
  }

  private void insert(final UUID venueId, final UUID authorId, final ItemKey key,
                      final JsonNode oldValue, final JsonNode newValue) {
    final VenueMetadataChange change = new VenueMetadataChange();
    change.setId(UUID.randomUUID());
    change.setVenueId(venueId);
    change.setFieldGroup(key.group());
    change.setFieldName(key.field());
    change.setOldValue(toJson(oldValue));
    change.setNewValue(toJson(newValue));
    change.setChangeSource(VenueMetadataChange.SOURCE_MANUAL);
    change.setCreatedBy(authorId);
    mapper.insert(change);
  }

  private String toJson(final JsonNode value) {
    return value == null ? null : jsonMapper.writeValueAsString(value);
  }

  /**
   * Indexes the {@code items} of a metadata document by their {@code {group, field}} key. A null,
   * blank or unparseable document — and any document without a well-formed {@code items} array —
   * yields an empty map, so a malformed side of the diff produces no rows.
   */
  private Map<ItemKey, JsonNode> itemsByKey(final String metadata) {
    if (metadata == null || metadata.isBlank()) {
      return Map.of();
    }
    final JsonNode items;
    try {
      final JsonNode doc = jsonMapper.readTree(metadata);
      items = doc == null ? null : doc.get("items");
    } catch (final RuntimeException ex) {
      return Map.of();
    }
    if (items == null || !items.isArray()) {
      return Map.of();
    }
    final Map<ItemKey, JsonNode> byKey = new LinkedHashMap<>();
    for (final JsonNode item : items) {
      final JsonNode field = item.get("field");
      if (field == null || field.isNull()) {
        continue;
      }
      final JsonNode group = item.get("group");
      byKey.put(new ItemKey(group == null || group.isNull() ? null : group.asText(), field.asText()),
          item.get("value"));
    }
    return byKey;
  }

  /**
   * The {@code {group, field}} identity of a metadata item; {@code group} is {@code null} for a
   * top-level item.
   */
  private record ItemKey(String group, String field) {
  }
}
