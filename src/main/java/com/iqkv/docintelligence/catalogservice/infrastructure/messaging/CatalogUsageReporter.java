/*
 * Copyright 2026 iQKV Foundation Team.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.iqkv.docintelligence.catalogservice.infrastructure.messaging;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import com.iqkv.docintelligence.catalogservice.infrastructure.config.RabbitMQConfig;
import com.iqkv.docintelligence.catalogservice.infrastructure.usage.CatalogMetricKeys;
import com.iqkv.foundation.usage.spi.MetricUnit;
import com.iqkv.foundation.usage.spi.SubjectType;
import com.iqkv.foundation.usage.spi.UsageEventKind;
import com.iqkv.foundation.usage.spi.UsageReportedEvent;
import com.iqkv.foundation.usage.spi.UsageReporter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Catalog's producer-side adapter for the platform metering layer.
 *
 * <p>Implements the neutral {@link UsageReporter} contract by publishing each statement to the
 * shared {@code iqkv.events} exchange under the {@code usage.reported} routing key, where billing's
 * usage ledger consumes it. Reporting is best-effort and idempotent on {@code eventId}, so a
 * duplicate or redelivered statement is collapsed by the ledger.
 *
 * <p>The bean exists only while messaging is enabled, matching this service's other RabbitMQ beans;
 * callers inject it optionally and simply skip metering when it is absent.
 */
@Component
@ConditionalOnProperty(name = "iqkv.messaging.rabbitmq.enabled", havingValue = "true")
public class CatalogUsageReporter implements UsageReporter {

  private static final Logger log = LoggerFactory.getLogger(CatalogUsageReporter.class);
  private static final String SOURCE = "docintelligence-catalog-service";

  private final RabbitTemplate rabbitTemplate;

  public CatalogUsageReporter(final RabbitTemplate rabbitTemplate) {
    this.rabbitTemplate = rabbitTemplate;
  }

  @Override
  public void report(final UsageReportedEvent event) {
    try {
      rabbitTemplate.convertAndSend(RabbitMQConfig.EVENTS_EXCHANGE, RabbitMQConfig.ROUTING_USAGE_REPORTED, event);
      log.debug("Reported usage metric={} subject={} delta={}", event.metric(), event.subjectKey(), event.value());
    } catch (final AmqpException e) {
      // Best-effort: metering must never fail an asset write; the snapshot pass repairs drift.
      log.warn("Failed to report usage metric={} subject={}: {}", event.metric(), event.subjectKey(), e.getMessage());
    }
  }

  /**
   * Reports a change in a tenant's stored asset count; positive when an asset is added, negative
   * when one is removed.
   *
   * @param tenantKey the tenant whose {@code catalog.objects} level changed
   * @param delta     the signed change in asset count
   */
  public void reportObjectDelta(final String tenantKey, final long delta) {
    reportDelta(tenantKey, CatalogMetricKeys.CATALOG_OBJECTS, MetricUnit.COUNT, delta);
  }

  /**
   * Reports a change in a tenant's stored bytes; positive when an asset is added, negative when one
   * is removed.
   *
   * @param tenantKey the tenant whose {@code catalog.storage.bytes} level changed
   * @param delta     the signed change in stored bytes
   */
  public void reportStorageBytesDelta(final String tenantKey, final long delta) {
    reportDelta(tenantKey, CatalogMetricKeys.CATALOG_STORAGE_BYTES, MetricUnit.BYTES, delta);
  }

  /**
   * Reports a change in a tenant's venue count; positive when a venue is added, negative when one
   * is removed.
   *
   * @param tenantKey the tenant whose {@code catalog.venues} level changed
   * @param delta     the signed change in venue count
   */
  public void reportVenueDelta(final String tenantKey, final long delta) {
    reportDelta(tenantKey, CatalogMetricKeys.CATALOG_VENUES, MetricUnit.COUNT, delta);
  }

  private void reportDelta(final String tenantKey, final String metric, final MetricUnit unit, final long delta) {
    report(new UsageReportedEvent(
        UUID.randomUUID().toString(),
        SubjectType.TENANT,
        tenantKey,
        metric,
        UsageEventKind.DELTA,
        delta,
        unit,
        Instant.now(),
        SOURCE,
        Map.of()));
  }
}
