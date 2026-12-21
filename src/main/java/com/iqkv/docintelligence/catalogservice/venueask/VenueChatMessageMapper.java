package com.iqkv.docintelligence.catalogservice.venueask;

import java.util.List;
import java.util.UUID;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * Persistence over the tenant {@code venue_chat_messages} table.
 */
@Mapper
public interface VenueChatMessageMapper {

  void insert(VenueChatMessage message);

  List<VenueChatMessage> findBySessionId(@Param("sessionId") UUID sessionId,
                                         @Param("limit") int limit,
                                         @Param("offset") int offset);

  /**
   * The newest turns of one session, newest first — the caller reverses them into speaking order.
   */
  List<VenueChatMessage> findRecentBySessionId(@Param("sessionId") UUID sessionId,
                                               @Param("limit") int limit);

  long countBySessionId(@Param("sessionId") UUID sessionId);

  void deleteBySessionId(@Param("sessionId") UUID sessionId);
}
