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
