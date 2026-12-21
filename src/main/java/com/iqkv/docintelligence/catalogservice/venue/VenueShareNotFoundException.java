package com.iqkv.docintelligence.catalogservice.venue;

import java.util.UUID;

import com.iqkv.docintelligence.catalogservice.shared.exception.ResourceNotFoundException;

/**
 * Thrown when a {@code venue_shares} row does not exist for the requested (venue, user) pair.
 *
 * <p>Caught by {@code GlobalExceptionHandler}, which maps it to HTTP 404 with an RFC-7807
 * problem detail body.
 */
public class VenueShareNotFoundException extends ResourceNotFoundException {

  public VenueShareNotFoundException(final UUID venueId, final UUID userId) {
    super("Venue share not found: venue=" + venueId + ", user=" + userId);
  }
}
