package com.iqkv.docintelligence.catalogservice.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Binds {@code iqkv.catalog.ai-search.*} from {@code application.yml}.
 *
 * <p>Gates the LLM query planner that extracts structured filters from a natural-language
 * semantic-search query. When disabled — or when the Ollama chat model is unavailable — the
 * catalog falls back to plain vector search.
 */
@ConfigurationProperties(prefix = "iqkv.catalog.ai-search")
public record VenueAiSearchProperties(
    @DefaultValue("true") boolean enabled
) {
}
