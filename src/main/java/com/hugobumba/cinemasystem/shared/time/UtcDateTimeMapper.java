package com.hugobumba.cinemasystem.shared.time;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

public final class UtcDateTimeMapper {

    private UtcDateTimeMapper() {
    }

    public static OffsetDateTime toUtcOffsetDateTime(LocalDateTime value) {
        if (value == null) {
            return null;
        }
        return value.atOffset(ZoneOffset.UTC);
    }
}

