package com.iqkv.docintelligence.catalogservice.venue;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.UUID;

import com.iqkv.docintelligence.catalogservice.infrastructure.config.VenueAiSearchProperties;
import com.iqkv.docintelligence.catalogservice.venue.dto.VenueDtos;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.ObjectProvider;

/**
 * Unit tests for the degradation contract of {@link VenueEnrichmentAssistantService}: when the
 * chat model is unavailable or the feature flag is off, the service must return {@code found=false}
 * rather than propagating an error.
 *
 * <p>The LLM-backed happy path is not exercised here — it requires a live Ollama instance and is
 * covered by integration tests.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("VenueEnrichmentAssistantService degradation contract")
class VenueEnrichmentAssistantServiceTest {

  @Mock
  private VenueService venueService;

  @Mock
  private VenueTextContentService venueTextContentService;

  @Mock
  private ObjectProvider<ChatClient.Builder> chatClientBuilderProvider;

  private static final UUID VENUE_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

  private static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-0000000000aa");

  private static final VenueDtos.VenueFieldExtractionRequest REQUEST =
      new VenueDtos.VenueFieldExtractionRequest(
          "capacity", "max_total", "Maximum capacity", "number", null, null, null);

  @Test
  @DisplayName("returns not-found when feature flag is disabled")
  void returnsNotFoundWhenDisabled() {
    // Arrange
    final var properties = new VenueAiSearchProperties(false);
    final var service = new VenueEnrichmentAssistantService(venueService, venueTextContentService, chatClientBuilderProvider, properties);

    // Act
    final var response = service.extract(VENUE_ID, REQUEST, USER_ID);

    // Assert
    assertThat(response.found()).isFalse();
    assertThat(response.value()).isNull();
    assertThat(response.group()).isEqualTo("capacity");
  }

  @Test
  @DisplayName("returns not-found when no chat client is available")
  void returnsNotFoundWhenNoChatClient() {
    // Arrange
    final var properties = new VenueAiSearchProperties(true);
    when(chatClientBuilderProvider.getIfAvailable()).thenReturn(null);
    final var service = new VenueEnrichmentAssistantService(venueService, venueTextContentService, chatClientBuilderProvider, properties);

    // Act
    final var response = service.extract(VENUE_ID, REQUEST, USER_ID);

    // Assert
    assertThat(response.found()).isFalse();
    assertThat(response.value()).isNull();
  }
}
