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
import java.util.UUID;

import com.iqkv.docintelligence.venue.VenueTextContent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Happy-path tests for {@link VenueTextContentDtoMapper}.
 */
class VenueTextContentDtoMapperTest {

  private static final UUID CONTENT_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
  private static final UUID VENUE_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
  private static final UUID ASSET_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
  private static final Instant CREATED_AT = Instant.parse("2026-01-01T00:00:00Z");
  private static final Instant UPDATED_AT = Instant.parse("2026-01-02T00:00:00Z");

  @Test
  @DisplayName("toResponse copies every field of the text-content row")
  void shouldMapResponse() {
    // Arrange
    final VenueTextContent content = new VenueTextContent();
    content.setId(CONTENT_ID);
    content.setVenueId(VENUE_ID);
    content.setSourceAssetId(ASSET_ID);
    content.setLabel("venue-menu.pdf");
    content.setContent("Sample menu text");
    content.setCreatedAt(CREATED_AT);
    content.setUpdatedAt(UPDATED_AT);

    // Act
    final var response = VenueTextContentDtoMapper.toResponse(content);

    // Assert
    assertThat(response.id()).isEqualTo(CONTENT_ID);
    assertThat(response.venueId()).isEqualTo(VENUE_ID);
    assertThat(response.sourceAssetId()).isEqualTo(ASSET_ID);
    assertThat(response.label()).isEqualTo("venue-menu.pdf");
    assertThat(response.content()).isEqualTo("Sample menu text");
    assertThat(response.createdAt()).isEqualTo(CREATED_AT);
    assertThat(response.updatedAt()).isEqualTo(UPDATED_AT);
  }

  @Test
  @DisplayName("toEntity generates an id and applies the write fields")
  void shouldCreateEntity() {
    // Arrange
    final var request = new VenueTextContentDtos.VenueTextContentWriteRequest(
        VENUE_ID, ASSET_ID, "venue-menu.pdf", "Sample menu text");

    // Act
    final VenueTextContent content = VenueTextContentDtoMapper.toEntity(request);

    // Assert
    assertThat(content.getId()).isNotNull();
    assertThat(content.getVenueId()).isEqualTo(VENUE_ID);
    assertThat(content.getSourceAssetId()).isEqualTo(ASSET_ID);
    assertThat(content.getLabel()).isEqualTo("venue-menu.pdf");
    assertThat(content.getContent()).isEqualTo("Sample menu text");
  }

  @Test
  @DisplayName("applyWrite overwrites every writable field")
  void shouldApplyWrite() {
    // Arrange
    final VenueTextContent content = new VenueTextContent();
    content.setLabel("old.pdf");
    content.setContent("old text");

    // Act
    VenueTextContentDtoMapper.applyWrite(content, new VenueTextContentDtos.VenueTextContentWriteRequest(
        VENUE_ID, null, "new.pdf", "new text"));

    // Assert
    assertThat(content.getVenueId()).isEqualTo(VENUE_ID);
    assertThat(content.getSourceAssetId()).isNull();
    assertThat(content.getLabel()).isEqualTo("new.pdf");
    assertThat(content.getContent()).isEqualTo("new text");
  }

  @Test
  @DisplayName("applyPatch overwrites only the non-null fields")
  void shouldApplyPatchOnlyNonNullFields() {
    // Arrange
    final VenueTextContent content = new VenueTextContent();
    content.setLabel("old.pdf");
    content.setContent("old text");

    // Act: only the label present
    VenueTextContentDtoMapper.applyPatch(content,
        new VenueTextContentDtos.VenueTextContentPatchRequest("new.pdf", null));

    // Assert
    assertThat(content.getLabel()).isEqualTo("new.pdf");
    assertThat(content.getContent()).isEqualTo("old text");

    // Act: nothing present leaves the row unchanged
    VenueTextContentDtoMapper.applyPatch(content,
        new VenueTextContentDtos.VenueTextContentPatchRequest(null, null));

    // Assert
    assertThat(content.getLabel()).isEqualTo("new.pdf");
    assertThat(content.getContent()).isEqualTo("old text");
  }
}
