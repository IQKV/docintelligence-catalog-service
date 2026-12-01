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
import java.util.List;
import java.util.UUID;

import com.iqkv.docintelligence.venue.VenueSmartNote;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Happy-path tests for {@link VenueSmartNoteDtoMapper}.
 */
class VenueSmartNoteDtoMapperTest {

  private static final UUID NOTE_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
  private static final UUID VENUE_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
  private static final UUID AUTHOR_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
  private static final UUID ASSET_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
  private static final Instant CREATED_AT = Instant.parse("2026-01-01T00:00:00Z");
  private static final Instant UPDATED_AT = Instant.parse("2026-01-02T00:00:00Z");

  @Test
  @DisplayName("toResponse copies every field of the note row")
  void shouldMapResponse() {
    // Act
    final var response = VenueSmartNoteDtoMapper.toResponse(note());

    // Assert
    assertThat(response.id()).isEqualTo(NOTE_ID);
    assertThat(response.venueId()).isEqualTo(VENUE_ID);
    assertThat(response.title()).isEqualTo("Follow up");
    assertThat(response.content()).isEqualTo("<p>Call the client</p>");
    assertThat(response.color()).isEqualTo("#fff9c4");
    assertThat(response.tags()).containsExactly("sales", "urgent");
    assertThat(response.authorId()).isEqualTo(AUTHOR_ID);
    assertThat(response.linkedAssetId()).isEqualTo(ASSET_ID);
    assertThat(response.sortOrder()).isEqualTo(3);
    assertThat(response.pinned()).isTrue();
    assertThat(response.createdAt()).isEqualTo(CREATED_AT);
    assertThat(response.updatedAt()).isEqualTo(UPDATED_AT);
  }

  @Test
  @DisplayName("toEntity copies the request and applies the documented defaults")
  void shouldCreateEntityWithDefaults() {
    // Arrange
    final var request = new VenueSmartNoteDtos.VenueSmartNoteCreateRequest(
        VENUE_ID, "Follow up", "<p>Call the client</p>", "#fff9c4",
        List.of("sales"), ASSET_ID, null, null);

    // Act
    final VenueSmartNote note = VenueSmartNoteDtoMapper.toEntity(request, AUTHOR_ID);

    // Assert
    assertThat(note.getId()).isNotNull();
    assertThat(note.getVenueId()).isEqualTo(VENUE_ID);
    assertThat(note.getTitle()).isEqualTo("Follow up");
    assertThat(note.getTags()).containsExactly("sales");
    assertThat(note.getAuthorId()).isEqualTo(AUTHOR_ID);
    assertThat(note.getLinkedAssetId()).isEqualTo(ASSET_ID);
    assertThat(note.getSortOrder()).isZero();
    assertThat(note.isPinned()).isFalse();
  }

  @Test
  @DisplayName("toEntity honours an explicit sort order and pin flag")
  void shouldCreateEntityWithExplicitValues() {
    // Arrange
    final var request = new VenueSmartNoteDtos.VenueSmartNoteCreateRequest(
        VENUE_ID, "Follow up", null, null, null, null, 5, Boolean.TRUE);

    // Act
    final VenueSmartNote note = VenueSmartNoteDtoMapper.toEntity(request, AUTHOR_ID);

    // Assert
    assertThat(note.getSortOrder()).isEqualTo(5);
    assertThat(note.isPinned()).isTrue();
  }

  private static VenueSmartNote note() {
    final VenueSmartNote note = new VenueSmartNote();
    note.setId(NOTE_ID);
    note.setVenueId(VENUE_ID);
    note.setTitle("Follow up");
    note.setContent("<p>Call the client</p>");
    note.setColor("#fff9c4");
    note.setTags(List.of("sales", "urgent"));
    note.setAuthorId(AUTHOR_ID);
    note.setLinkedAssetId(ASSET_ID);
    note.setSortOrder(3);
    note.setPinned(true);
    note.setCreatedAt(CREATED_AT);
    note.setUpdatedAt(UPDATED_AT);
    return note;
  }
}
