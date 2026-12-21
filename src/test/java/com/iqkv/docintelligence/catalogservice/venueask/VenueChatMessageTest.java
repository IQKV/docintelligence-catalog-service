package com.iqkv.docintelligence.catalogservice.venueask;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Happy-path tests for the {@link VenueChatMessage} row model.
 */
class VenueChatMessageTest {

  @Test
  @DisplayName("getters return the values written through setters")
  void shouldGetAndSetAllFields() {
    // Arrange
    final VenueChatMessage message = new VenueChatMessage();
    final UUID id = UUID.randomUUID();
    final UUID sessionId = UUID.randomUUID();
    final Instant createdAt = Instant.parse("2026-01-01T00:00:00Z");

    // Act
    message.setId(id);
    message.setSessionId(sessionId);
    message.setRole(MessageRole.ASSISTANT);
    message.setContent("The venue seats 200 guests.");
    message.setSources("[{\"label\":\"menu.pdf\"}]");
    message.setCreatedAt(createdAt);

    // Assert
    assertThat(message.getId()).isEqualTo(id);
    assertThat(message.getSessionId()).isEqualTo(sessionId);
    assertThat(message.getRole()).isEqualTo(MessageRole.ASSISTANT);
    assertThat(message.getContent()).isEqualTo("The venue seats 200 guests.");
    assertThat(message.getSources()).isEqualTo("[{\"label\":\"menu.pdf\"}]");
    assertThat(message.getCreatedAt()).isEqualTo(createdAt);
  }
}
