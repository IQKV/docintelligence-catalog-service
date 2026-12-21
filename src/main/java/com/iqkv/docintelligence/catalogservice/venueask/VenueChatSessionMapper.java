package com.iqkv.docintelligence.catalogservice.venueask;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * Persistence over the tenant {@code venue_chat_sessions} table.
 */
@Mapper
public interface VenueChatSessionMapper {

  void insert(VenueChatSession session);

  void update(VenueChatSession session);

  void delete(@Param("id") UUID id);

  Optional<VenueChatSession> findById(@Param("id") UUID id);

  List<VenueChatSession> findByUserId(@Param("userId") UUID userId,
                                      @Param("limit") int limit,
                                      @Param("offset") int offset);

  long countByUserId(@Param("userId") UUID userId);
}
