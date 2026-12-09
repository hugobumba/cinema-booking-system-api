package com.hugobumba.cinemasystem.shared.time;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class UtcDateTimeMapperTest {

    @Test
    void toUtcOffsetDateTimeShouldAttachUtcOffset() {
        LocalDateTime value = LocalDateTime.of(2026, 12, 9, 15, 30, 45);

        var result = UtcDateTimeMapper.toUtcOffsetDateTime(value);

        assertEquals(ZoneOffset.UTC, result.getOffset());
        assertEquals(value, result.toLocalDateTime());
    }

    @Test
    void toUtcOffsetDateTimeShouldReturnNullForNullInput() {
        assertNull(UtcDateTimeMapper.toUtcOffsetDateTime(null));
    }
}

