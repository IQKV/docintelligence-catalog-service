package com.iqkv.docintelligence.catalogservice.venue;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Tests JSONB filter generation for metadata fields used by tenant venue search.
 */
@DisplayName("VenueSemanticSearchService filters")
class VenueSemanticSearchServiceTest {

  @Test
  @DisplayName("matches new profile categories and legacy venue-type representations")
  void matchesProfileAndLegacyVenueCategories() {
    final VenueSemanticSearchService.Filter filter = VenueSemanticSearchService.buildFilter(
        null, List.of("Warehouse or industrial space"), null, null, null, List.of(), null);

    assertThat(filter.sql())
        .contains("'group', 'profile', 'field', 'category', 'value', ?")
        .contains("'group', 'venue_type', 'field', 'venue_type', 'value', ?")
        .contains("'group', 'venue_type', 'field', 'venue_type', 'value', jsonb_build_array(?)");
    assertThat(filter.binders()).hasSize(3);
  }

  @Test
  @DisplayName("omits category predicates when no category was requested")
  void omitsCategoryPredicatesWithoutFilterValues() {
    final VenueSemanticSearchService.Filter filter = VenueSemanticSearchService.buildFilter(
        null, List.of(), null, null, null, List.of(), null);

    assertThat(filter.sql()).isEmpty();
    assertThat(filter.binders()).isEmpty();
  }
}
