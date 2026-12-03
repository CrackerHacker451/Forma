package com.forma.selfcare;

import java.time.ZonedDateTime;

final class ReminderTimes {
    static long next(ZonedDateTime now, int minute) {
        if (minute < 0 || minute >= 1440) throw new IllegalArgumentException("Minute outside day");
        ZonedDateTime candidate = now.toLocalDate().atTime(minute / 60, minute % 60).atZone(now.getZone());
        if (!candidate.isAfter(now)) {
            candidate = now.toLocalDate().plusDays(1).atTime(minute / 60, minute % 60).atZone(now.getZone());
        }
        return candidate.toInstant().toEpochMilli();
    }
}
