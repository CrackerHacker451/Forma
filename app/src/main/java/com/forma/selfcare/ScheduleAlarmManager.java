package com.forma.selfcare;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;

public final class ScheduleAlarmManager {

    public static final String ALARM_ACTION = "com.forma.selfcare.SCHEDULE_ALARM";
    public static final String ALARM_CHANNEL_ID = "forma_schedule_channel";

    public static void ensureChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                ALARM_CHANNEL_ID,
                "Schedule & Activity Alarms",
                NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Alarms and notification reminders for scheduled study blocks and workouts.");
            channel.setLockscreenVisibility(android.app.Notification.VISIBILITY_PUBLIC);
            channel.enableVibration(true);

            NotificationManager nm = context.getSystemService(NotificationManager.class);
            if (nm != null) {
                nm.createNotificationChannel(channel);
            }
        }
    }

    public static void setBlockAlarm(Context context, String blockId, String title, String startTimeStr) {
        ensureChannel(context);

        try {
            String[] parts = startTimeStr.split(":");
            int hour = Integer.parseInt(parts[0].trim());
            int minute = Integer.parseInt(parts[1].trim());

            ZonedDateTime now = ZonedDateTime.now();
            ZonedDateTime alarmTime = LocalDate.now().atTime(hour, minute).atZone(ZoneId.systemDefault());

            if (!alarmTime.isAfter(now)) {
                alarmTime = alarmTime.plusDays(1);
            }

            long triggerAtMillis = alarmTime.toInstant().toEpochMilli();

            Intent intent = new Intent(context, ReminderReceiver.class);
            intent.setAction(ALARM_ACTION);
            intent.putExtra("block_id", blockId);
            intent.putExtra("title", title);

            int requestCode = Math.abs(blockId.hashCode());
            PendingIntent pi = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            if (am != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi);
                } else {
                    am.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void cancelBlockAlarm(Context context, String blockId) {
        try {
            Intent intent = new Intent(context, ReminderReceiver.class);
            intent.setAction(ALARM_ACTION);
            int requestCode = Math.abs(blockId.hashCode());
            PendingIntent pi = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE
            );

            if (pi != null) {
                AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
                if (am != null) {
                    am.cancel(pi);
                }
                pi.cancel();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
