package com.iqkv.docintelligence.catalogservice.shared.exception;

/**
 * Thrown when a requested resource does not exist.
 *
 * <p>Caught by {@code GlobalExceptionHandler}, which maps it to HTTP 404 with an
 * RFC-7807 problem detail body.
 *
 * <p>Domain-specific not-found exceptions extend this class so the global handler
 * picks them up automatically.
 */
public class ResourceNotFoundException extends RuntimeException {

  public ResourceNotFoundException(final String message) {
    super(message);
  }

  public ResourceNotFoundException(final String message, final Throwable cause) {
    super(message, cause);
  }
}
