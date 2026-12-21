package com.iqkv.docintelligence.catalogservice.venueask;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Happy-path tests for the {@link VenueChatSession} row model.
 */
class VenueChatSessionTest {

  @Test
  @DisplayName("getters return the values written through setters")
  void shouldGetAndSetAllFields() {
    // Arrange
    final VenueChatSession session = new VenueChatSession();
    final UUID id = UUID.randomUUID();
    final UUID userId = UUID.randomUUID();
    final Instant createdAt = Instant.parse("2026-01-01T00:00:00Z");
    final Instant updatedAt = Instant.parse("2026-01-02T00:00:00Z");

    // Act
    session.setId(id);
    session.setUserId(userId);
    session.setTitle("Roof options");
    session.setModel("llama3.2");
    session.setCreatedAt(createdAt);
    session.setUpdatedAt(updatedAt);

    // Assert
    assertThat(session.getId()).isEqualTo(id);
    assertThat(session.getUserId()).isEqualTo(userId);
    assertThat(session.getTitle()).isEqualTo("Roof options");
    assertThat(session.getModel()).isEqualTo("llama3.2");
    assertThat(session.getCreatedAt()).isEqualTo(createdAt);
    assertThat(session.getUpdatedAt()).isEqualTo(updatedAt);
  }
}
