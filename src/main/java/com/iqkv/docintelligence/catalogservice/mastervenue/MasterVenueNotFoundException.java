package com.iqkv.docintelligence.catalogservice.mastervenue;

import com.iqkv.docintelligence.catalogservice.shared.exception.ResourceNotFoundException;

/**
 * Thrown when a master venue cannot be found by its identifier.
 *
 * <p>Extends {@link ResourceNotFoundException} so the global handler maps it to HTTP 404.
 */
public class MasterVenueNotFoundException extends ResourceNotFoundException {

  public MasterVenueNotFoundException(final Object id) {
    super("Master venue not found: " + id);
  }
}
