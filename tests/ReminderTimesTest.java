package com.forma.selfcare;
import java.time.*;
class ReminderTimesTest {
    public static void main(String[] args) {
        ZoneId zone=ZoneId.of("Asia/Kolkata");
        ZonedDateTime now=ZonedDateTime.of(2026,12,4,7,30,0,0,zone);
        if(ReminderTimes.next(now,480)!=now.withHour(8).withMinute(0).toInstant().toEpochMilli())throw new AssertionError("same day");
        if(ReminderTimes.next(now,420)!=now.plusDays(1).withHour(7).withMinute(0).toInstant().toEpochMilli())throw new AssertionError("next day");
        ZonedDateTime dst=ZonedDateTime.of(2026,3,7,10,0,0,0,ZoneId.of("America/New_York"));
        if(ReminderTimes.next(dst,480)!=dst.plusDays(1).withHour(8).toInstant().toEpochMilli())throw new AssertionError("DST");
        LocalDate today=now.toLocalDate();
        if(Plan.calculateStreak(today,d->d.equals(today.minusDays(1))?4:0)!=1)throw new AssertionError("streak");
        System.out.println("Reminder time and streak tests passed.");
    }
}
