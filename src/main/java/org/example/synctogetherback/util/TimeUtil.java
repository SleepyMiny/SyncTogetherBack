package org.example.synctogetherback.util;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.Instant;

public class TimeUtil {
    public static Instant toUtc(OffsetDateTime odt) {
        return odt.toInstant();
    }
}
