package com.iqkv.docintelligence.catalogservice.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Binds {@code iqkv.messaging.rabbitmq.*} from {@code application.yml}.
 *
 * <p>{@code enabled} drives {@code @ConditionalOnProperty} in {@link RabbitMQConfig}
 * and {@code TenantProvisioningConsumer} — set to {@code false} in the base config
 * and flipped to {@code true} per profile (local, sit, uat, prd).
 */
@Validated
@ConfigurationProperties(prefix = "iqkv.messaging.rabbitmq")
public record MessagingConfigurationProperties(boolean enabled) {
}
