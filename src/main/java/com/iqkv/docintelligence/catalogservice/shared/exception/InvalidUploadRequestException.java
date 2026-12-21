package com.iqkv.docintelligence.catalogservice.shared.exception;

/**
 * Thrown when a venue deck upload request fails validation at a trust boundary — unsupported
 * content type, file size over the configured maximum, an object key that does not match the
 * document being confirmed, or an object that was not actually uploaded to storage.
 *
 * <p>Caught by {@code GlobalExceptionHandler}, which maps it to HTTP 400 with an RFC-7807 problem
 * detail body.
 */
public class InvalidUploadRequestException extends RuntimeException {

  public InvalidUploadRequestException(final String message) {
    super(message);
  }
}
