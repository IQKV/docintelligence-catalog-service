package com.iqkv.docintelligence.catalogservice.infrastructure.config;

import jakarta.validation.constraints.NotNull;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Binds {@code iqkv.platform.*} from {@code application.yml}.
 *
 * <p>Platform-wide settings must be consistent across all core services
 * (IAM, Billing, CMS, etc.) — they all read the same {@code ROLLOUT_MODE}
 * environment variable.
 */
@Validated
@ConfigurationProperties(prefix = "iqkv.platform")
public record PlatformConfigurationProperties(
    @NotNull RolloutMode rolloutMode
) {

  public boolean isSingleTenant() {
    return rolloutMode == RolloutMode.SINGLE_TENANT;
  }

  public boolean isMultiTenant() {
    return rolloutMode == RolloutMode.MULTI_TENANT;
  }
}
