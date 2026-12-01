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

package com.iqkv.docintelligence.catalogservice.venueask.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.iqkv.docintelligence.catalogservice.venueask.MessageRole;
import com.iqkv.docintelligence.catalogservice.venueask.VenueChatMessage;
import com.iqkv.docintelligence.catalogservice.venueask.VenueChatSession;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Happy-path tests for {@link VenueChatDtoMapper}, including the JSON source boundary.
 */
class VenueChatDtoMapperTest {

  private static final UUID SESSION_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
  private static final UUID USER_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
  private static final UUID MESSAGE_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
  private static final Instant CREATED_AT = Instant.parse("2026-01-01T00:00:00Z");

  @Test
  @DisplayName("toSessionResponse copies every field of the session row")
  void shouldMapSessionResponse() {
    // Arrange
    final VenueChatSession session = new VenueChatSession();
    session.setId(SESSION_ID);
    session.setUserId(USER_ID);
    session.setTitle("Roof options");
    session.setModel("llama3.2");
    session.setCreatedAt(CREATED_AT);
    session.setUpdatedAt(CREATED_AT);

    // Act
    final var response = VenueChatDtoMapper.toSessionResponse(session);

    // Assert
    assertThat(response.id()).isEqualTo(SESSION_ID);
    assertThat(response.userId()).isEqualTo(USER_ID);
    assertThat(response.title()).isEqualTo("Roof options");
    assertThat(response.model()).isEqualTo("llama3.2");
    assertThat(response.createdAt()).isEqualTo(CREATED_AT);
  }

  @Test
  @DisplayName("toMessageResponse returns an empty source list when the row carries none")
  void shouldMapMessageWithoutSources() {
    // Arrange
    final VenueChatMessage message = new VenueChatMessage();
    message.setId(MESSAGE_ID);
    message.setSessionId(SESSION_ID);
    message.setRole(MessageRole.USER);
    message.setContent("Which venues fit 200 guests?");
    message.setCreatedAt(CREATED_AT);

    // Act
    final var response = VenueChatDtoMapper.toMessageResponse(message);

    // Assert
    assertThat(response.id()).isEqualTo(MESSAGE_ID);
    assertThat(response.sessionId()).isEqualTo(SESSION_ID);
    assertThat(response.role()).isEqualTo(MessageRole.USER);
    assertThat(response.content()).isEqualTo("Which venues fit 200 guests?");
    assertThat(response.sources()).isEmpty();
  }

  @Test
  @DisplayName("toMessageResponse returns an empty source list for a blank column")
  void shouldMapMessageWithBlankSources() {
    // Arrange
    final VenueChatMessage message = new VenueChatMessage();
    message.setId(MESSAGE_ID);
    message.setRole(MessageRole.ASSISTANT);
    message.setContent("No grounding.");
    message.setSources("   ");

    // Act
    final var response = VenueChatDtoMapper.toMessageResponse(message);

    // Assert
    assertThat(response.sources()).isEmpty();
  }

  @Test
  @DisplayName("toMessageResponse returns an empty source list for an unreadable column")
  void shouldMapMessageWithUnreadableSources() {
    // Arrange
    final VenueChatMessage message = new VenueChatMessage();
    message.setId(MESSAGE_ID);
    message.setRole(MessageRole.ASSISTANT);
    message.setContent("Broken row.");
    message.setSources("{not valid json");

    // Act
    final var response = VenueChatDtoMapper.toMessageResponse(message);

    // Assert
    assertThat(response.sources()).isEmpty();
  }

  @Test
  @DisplayName("toMessageResponse parses the persisted sources back into the response")
  void shouldRoundTripSources() {
    // Arrange
    final var source = new VenueAskDtos.VenueAskSource(
        UUID.fromString("44444444-4444-4444-4444-444444444444"),
        UUID.fromString("55555555-5555-5555-5555-555555555555"),
        "venue-menu.pdf", "Seats 200 guests", 2, 0.91);
    final VenueChatMessage message = new VenueChatMessage();
    message.setId(MESSAGE_ID);
    message.setRole(MessageRole.ASSISTANT);
    message.setContent("It seats 200.");
    message.setSources(VenueChatDtoMapper.sourcesToJson(List.of(source)));

    // Act
    final var response = VenueChatDtoMapper.toMessageResponse(message);

    // Assert
    assertThat(response.sources()).containsExactly(source);
  }

  @Test
  @DisplayName("sourcesToJson returns null when there is nothing to cite")
  void shouldSerialiseNoSourcesToNull() {
    assertThat(VenueChatDtoMapper.sourcesToJson(null)).isNull();
    assertThat(VenueChatDtoMapper.sourcesToJson(List.of())).isNull();
  }
}
