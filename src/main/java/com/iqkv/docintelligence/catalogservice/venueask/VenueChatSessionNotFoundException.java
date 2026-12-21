package com.iqkv.docintelligence.catalogservice.venueask;

import java.util.UUID;

import com.iqkv.docintelligence.catalogservice.shared.exception.ResourceNotFoundException;

/**
 * Thrown when a chat session does not exist in the active tenant schema, or is not owned by the
 * requesting user. Mapped to HTTP 404 by {@code GlobalExceptionHandler}.
 */
public class VenueChatSessionNotFoundException extends ResourceNotFoundException {

  public VenueChatSessionNotFoundException(final UUID id) {
    super("Chat session not found: " + id);
  }
}
