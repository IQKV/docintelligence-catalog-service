package com.iqkv.docintelligence.catalogservice.infrastructure.usage;

/**
 * Metric keys this service reports, as registered in the billing metering catalog
 * ({@code iqkv.usage.metrics}).
 *
 * <p>Held locally so adding a metric does not require a usage-SPI change; the values must match the
 * {@code namespace.key} strings declared in billing's configuration.
 */
public final class CatalogMetricKeys {

  /**
   * Number of assets stored by a tenant ({@code catalog.objects}).
   */
  public static final String CATALOG_OBJECTS = "catalog.objects";

  /**
   * Total bytes stored by a tenant across all of its assets ({@code catalog.storage.bytes}).
   */
  public static final String CATALOG_STORAGE_BYTES = "catalog.storage.bytes";

  /**
   * Number of venues owned by a tenant ({@code catalog.venues}).
   */
  public static final String CATALOG_VENUES = "catalog.venues";

  private CatalogMetricKeys() {
    // Utility class
  }
}
