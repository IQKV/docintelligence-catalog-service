package com.iqkv.docintelligence.catalogservice.venueask.dto;

import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.iqkv.docintelligence.catalogservice.venueask.MessageRole;

/**
 * Request and response records for the catalog chat session surface.
 *
 * <p>The shapes mirror the existing AI chat client contract so the venue UI can point at these
 * catalog endpoints without any DTO change — the client swaps the endpoint, not the payload.
 */
public final class VenueChatDtos {

  private VenueChatDtos() {
  }

  /**
   * Request to send a message. {@code sessionId} is nullable — null means create a new session.
   *
   * @param venueId optional venue to ground this turn on. When present the turn is answered from
   *                that single venue's profile and source chunks instead of the whole catalogue.
   * @param persona optional key of a configured persona overlay to apply to this turn; unknown or
   *                blank keys fall back to the base assistant
   */
  public record SendMessageRequest(UUID sessionId, UUID venueId, @NotBlank String content, String model,
                                   String persona) {
  }

  /**
   * One chat turn's reply.
   *
   * @param sources the source chunks the reply was grounded in, empty when the turn was grounded
   *                in the catalogue as a whole rather than in one venue's text contents.
   */
  public record ChatResponse(UUID sessionId, String sessionTitle, String reply, String model, Instant timestamp,
                             List<VenueAskDtos.VenueAskSource> sources) {
  }

  public record SessionResponse(UUID id, UUID userId, String title, String model, Instant createdAt,
                                Instant updatedAt) {
  }

  public record SessionListResponse(List<SessionResponse> items, long totalElements) {
  }

  /**
   * One persisted chat turn.
   *
   * @param sources the source chunks an assistant turn was grounded in, carried so citations
   *                survive a reload; empty for user turns and for catalogue-grounded assistant
   *                turns.
   */
  public record MessageResponse(UUID id, UUID sessionId, MessageRole role, String content, Instant createdAt,
                                List<VenueAskDtos.VenueAskSource> sources) {
  }

  public record MessageListResponse(List<MessageResponse> items, long totalElements) {
  }
}
