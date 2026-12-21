package com.iqkv.docintelligence.catalogservice.venue;

import com.iqkv.docintelligence.catalogservice.shared.exception.ResourceNotFoundException;

/**
 * Thrown when a requested venue text-content row does not exist in the active tenant schema.
 *
 * <p>Caught by {@code GlobalExceptionHandler}, which maps it to HTTP 404 with an RFC-7807 problem
 * detail body.
 */
public class VenueTextContentNotFoundException extends ResourceNotFoundException {

  public VenueTextContentNotFoundException(final Object id) {
    super("VenueTextContent not found: " + id);
  }
}
