package com.iqkv.docintelligence.catalogservice.venueask;

/**
 * Author of one chat turn. {@code SYSTEM} is reserved — the catalog chat persists only the
 * {@code USER} and {@code ASSISTANT} turns.
 */
public enum MessageRole {
  USER, ASSISTANT, SYSTEM
}
