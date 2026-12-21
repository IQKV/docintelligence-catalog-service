package com.iqkv.docintelligence.catalogservice.venueask;

import com.iqkv.docintelligence.catalogservice.shared.exception.BadRequestException;

/**
 * Thrown when a message is rejected by the prompt-injection guard.
 *
 * <p>Mapped to HTTP 400 by {@code GlobalExceptionHandler}. The matched rule is carried for
 * logging only and is deliberately never echoed back to the caller.
 */
public class PromptInjectionException extends BadRequestException {

  private final String rule;

  public PromptInjectionException(final String rule) {
    // The message stays generic: the matched rule is carried for logging only and is never
    // echoed back to the caller.
    super("Message rejected by the prompt-injection guard");
    this.rule = rule;
  }

  public String getRule() {
    return rule;
  }
}
