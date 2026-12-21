package com.iqkv.docintelligence.catalogservice.shared.exception;

/**
 * Thrown when a request is well-formed but cannot be served as sent.
 *
 * <p>Caught by {@code GlobalExceptionHandler}, which maps it to HTTP 400 with an RFC-7807
 * problem detail body. Slice-specific rejections extend this class so the global handler picks
 * them up automatically.
 */
public class BadRequestException extends RuntimeException {

  public BadRequestException(final String message) {
    super(message);
  }
}
