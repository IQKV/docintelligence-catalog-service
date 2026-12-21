package com.iqkv.docintelligence.catalogservice.venueask;

import java.time.Instant;
import java.util.UUID;

/**
 * One turn of a {@link VenueChatSession}.
 */
public class VenueChatMessage {

  private UUID id;
  private UUID sessionId;
  private MessageRole role;
  private String content;
  /**
   * Denormalised JSONB copy of the sources this turn cited; null on user turns.
   */
  private String sources;
  private Instant createdAt;

  public UUID getId() {
    return id;
  }

  public void setId(final UUID id) {
    this.id = id;
  }

  public UUID getSessionId() {
    return sessionId;
  }

  public void setSessionId(final UUID sessionId) {
    this.sessionId = sessionId;
  }

  public MessageRole getRole() {
    return role;
  }

  public void setRole(final MessageRole role) {
    this.role = role;
  }

  public String getContent() {
    return content;
  }

  public void setContent(final String content) {
    this.content = content;
  }

  public String getSources() {
    return sources;
  }

  public void setSources(final String sources) {
    this.sources = sources;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public void setCreatedAt(final Instant createdAt) {
    this.createdAt = createdAt;
  }
}
