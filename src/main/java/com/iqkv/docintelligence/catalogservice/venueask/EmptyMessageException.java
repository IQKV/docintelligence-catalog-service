package com.iqkv.docintelligence.catalogservice.venueask;

import com.iqkv.docintelligence.catalogservice.shared.exception.BadRequestException;

/**
 * Thrown when a chat message or question carries no visible text.
 *
 * <p>Covers input that is null, blank, or made only of invisible characters that normalisation
 * strips away. Mapped to HTTP 400 by {@code GlobalExceptionHandler}.
 */
public class EmptyMessageException extends BadRequestException {

  public EmptyMessageException() {
    super("Message must contain visible text");
  }
}
