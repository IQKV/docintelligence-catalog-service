package com.iqkv.docintelligence.catalogservice.venue;

import com.iqkv.docintelligence.catalogservice.shared.exception.ResourceNotFoundException;

/**
 * Thrown when a requested tenant venue does not exist in the active tenant schema.
 *
 * <p>Caught by {@code GlobalExceptionHandler}, which maps it to HTTP 404 with an RFC-7807 problem
 * detail body.
 */
public class VenueNotFoundException extends ResourceNotFoundException {

  public VenueNotFoundException(final Object id) {
    super("Venue not found: " + id);
  }
}
