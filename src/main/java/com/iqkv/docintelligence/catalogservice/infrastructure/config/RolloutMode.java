package com.iqkv.docintelligence.catalogservice.infrastructure.config;

/**
 * Platform-wide tenancy rollout mode.
 *
 * <p>Must be kept in sync with the IAM service declaration — all core services
 * (IAM, Billing, CMS, etc.) read the same {@code ROLLOUT_MODE} environment variable
 * and must behave consistently.
 *
 * <ul>
 *   <li>{@link #MULTI_TENANT} — each user signup creates a new tenant schema.
 *       Tenant context is resolved from the {@code X-Tenant-ID} header or the
 *       {@code tenant_id} JWT claim on every request.</li>
 *   <li>{@link #SINGLE_TENANT} — all users share a single pre-provisioned tenant
 *       schema. Tenant context is resolved from the default tenant key.</li>
 * </ul>
 */
public enum RolloutMode {
  MULTI_TENANT,
  SINGLE_TENANT
}
