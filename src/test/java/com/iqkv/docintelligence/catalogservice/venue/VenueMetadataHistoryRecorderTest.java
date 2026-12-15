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

package com.iqkv.docintelligence.catalogservice.venue;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.util.UUID;

import com.iqkv.docintelligence.venue.VenueMetadataChange;
import com.iqkv.docintelligence.venue.VenueMetadataChangeMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
@DisplayName("VenueMetadataHistoryRecorder Unit Tests")
class VenueMetadataHistoryRecorderTest {

  private static final UUID VENUE_ID = UUID.fromString("00000000-0000-0000-0000-0000000000bb");
  private static final UUID AUTHOR_ID = UUID.fromString("00000000-0000-0000-0000-0000000000aa");

  @Mock
  private VenueMetadataChangeMapper mapper;
  @Captor
  private ArgumentCaptor<VenueMetadataChange> changeCaptor;

  private VenueMetadataHistoryRecorder recorder;

  @BeforeEach
  void setUp() {
    recorder = new VenueMetadataHistoryRecorder(mapper, JsonMapper.builder().build());
  }

  @Test
  @DisplayName("records a modified field with its before and after value")
  void recordsModifiedField() {
    recorder.record(VENUE_ID,
        "{\"_schema_version\":1,\"items\":[{\"group\":\"capacity\",\"field\":\"max_total\",\"value\":100}]}",
        "{\"_schema_version\":1,\"items\":[{\"group\":\"capacity\",\"field\":\"max_total\",\"value\":120}]}",
        AUTHOR_ID);

    verify(mapper).insert(changeCaptor.capture());
    final VenueMetadataChange change = changeCaptor.getValue();
    assertThat(change.getId()).isNotNull();
    assertThat(change.getVenueId()).isEqualTo(VENUE_ID);
    assertThat(change.getFieldGroup()).isEqualTo("capacity");
    assertThat(change.getFieldName()).isEqualTo("max_total");
    assertThat(change.getOldValue()).isEqualTo("100");
    assertThat(change.getNewValue()).isEqualTo("120");
    assertThat(change.getChangeSource()).isEqualTo(VenueMetadataChange.SOURCE_MANUAL);
    assertThat(change.getCreatedBy()).isEqualTo(AUTHOR_ID);
  }

  @Test
  @DisplayName("records an added field with a null old value")
  void recordsAddedField() {
    recorder.record(VENUE_ID, "{\"_schema_version\":1}",
        "{\"_schema_version\":1,\"items\":[{\"group\":\"profile\",\"field\":\"category\",\"value\":\"loft\"}]}",
        AUTHOR_ID);

    verify(mapper).insert(changeCaptor.capture());
    final VenueMetadataChange change = changeCaptor.getValue();
    assertThat(change.getFieldGroup()).isEqualTo("profile");
    assertThat(change.getFieldName()).isEqualTo("category");
    assertThat(change.getOldValue()).isNull();
    assertThat(change.getNewValue()).isEqualTo("\"loft\"");
  }

  @Test
  @DisplayName("records a removed field with a null new value")
  void recordsRemovedField() {
    recorder.record(VENUE_ID,
        "{\"_schema_version\":1,\"items\":[{\"group\":\"capacity\",\"field\":\"max_total\",\"value\":100}]}",
        "{\"_schema_version\":1}",
        AUTHOR_ID);

    verify(mapper).insert(changeCaptor.capture());
    final VenueMetadataChange change = changeCaptor.getValue();
    assertThat(change.getFieldGroup()).isEqualTo("capacity");
    assertThat(change.getFieldName()).isEqualTo("max_total");
    assertThat(change.getOldValue()).isEqualTo("100");
    assertThat(change.getNewValue()).isNull();
  }

  @Test
  @DisplayName("records nothing when the item values are unchanged")
  void recordsNothingWhenUnchanged() {
    recorder.record(VENUE_ID,
        "{\"_schema_version\":1,\"items\":[{\"group\":\"capacity\",\"field\":\"max_total\",\"value\":100}]}",
        "{ \"_schema_version\" : 1 , \"items\" : [ { \"field\" : \"max_total\" , \"group\" : \"capacity\" , \"value\" : 100 } ] }",
        AUTHOR_ID);

    verify(mapper, never()).insert(any(VenueMetadataChange.class));
  }

  @Test
  @DisplayName("records one row per changed field and ignores non-item keys")
  void recordsOneRowPerChangedField() {
    recorder.record(VENUE_ID,
        "{\"_schema_version\":1,\"items\":[{\"group\":\"capacity\",\"field\":\"max_total\",\"value\":100},"
            + "{\"group\":\"profile\",\"field\":\"category\",\"value\":\"loft\"}]}",
        "{\"_schema_version\":2,\"items\":[{\"group\":\"capacity\",\"field\":\"max_total\",\"value\":120},"
            + "{\"group\":\"profile\",\"field\":\"category\",\"value\":\"loft\"}]}",
        AUTHOR_ID);

    verify(mapper, times(1)).insert(any(VenueMetadataChange.class));
  }

  @Test
  @DisplayName("records nothing for a null author (platform-admin surface)")
  void recordsNothingForNullAuthor() {
    recorder.record(VENUE_ID, "{\"_schema_version\":1}",
        "{\"_schema_version\":1,\"items\":[{\"group\":\"profile\",\"field\":\"category\",\"value\":\"loft\"}]}",
        null);

    verify(mapper, never()).insert(any(VenueMetadataChange.class));
  }
}
