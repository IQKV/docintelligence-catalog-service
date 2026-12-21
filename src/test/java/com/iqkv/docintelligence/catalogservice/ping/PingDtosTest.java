package com.iqkv.docintelligence.catalogservice.ping;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Happy-path tests for the {@link PingDtos} response records.
 */
class PingDtosTest {

  @Test
  @DisplayName("PublicPongResponse exposes its message and timestamp")
  void shouldExposePublicPongResponse() {
    // Arrange
    final Instant timestamp = Instant.parse("2026-01-01T00:00:00Z");

    // Act
    final var response = new PingDtos.PublicPongResponse("pong", timestamp);

    // Assert
    assertThat(response.message()).isEqualTo("pong");
    assertThat(response.timestamp()).isEqualTo(timestamp);
  }

  @Test
  @DisplayName("TenantPongResponse echoes the tenant key")
  void shouldExposeTenantPongResponse() {
    // Arrange
    final Instant timestamp = Instant.parse("2026-01-01T00:00:00Z");

    // Act
    final var response = new PingDtos.TenantPongResponse("pong", "acme", timestamp);

    // Assert
    assertThat(response.message()).isEqualTo("pong");
    assertThat(response.tenantKey()).isEqualTo("acme");
    assertThat(response.timestamp()).isEqualTo(timestamp);
  }

  @Test
  @DisplayName("AdminPongResponse echoes the actor id")
  void shouldExposeAdminPongResponse() {
    // Arrange
    final Instant timestamp = Instant.parse("2026-01-01T00:00:00Z");

    // Act
    final var response = new PingDtos.AdminPongResponse("pong", "user-1", timestamp);

    // Assert
    assertThat(response.message()).isEqualTo("pong");
    assertThat(response.actorId()).isEqualTo("user-1");
    assertThat(response.timestamp()).isEqualTo(timestamp);
  }
}
