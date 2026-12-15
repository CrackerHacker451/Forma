package com.forma.selfcare;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public final class ReminderReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        String action = i.getAction();
        if (ScheduleAlarmManager.ALARM_ACTION.equals(action)) {
            String title = i.getStringExtra("title");
            if (title == null || title.isEmpty()) title = "Forma Scheduled Activity";

            ScheduleAlarmManager.ensureChannel(c);
            Intent openApp = new Intent(c, MainActivity.class)
                    .setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    .putExtra("open_tab", "Schedule");

            PendingIntent pi = PendingIntent.getActivity(c, (int) System.currentTimeMillis(), openApp, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            Notification n = new Notification.Builder(c, ScheduleAlarmManager.ALARM_CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_notification)
                    .setContentTitle("⏰ " + title)
                    .setContentText("It's time for your scheduled block. Tap to open Forma!")
                    .setContentIntent(pi)
                    .setAutoCancel(true)
                    .setDefaults(Notification.DEFAULT_ALL)
                    .setVisibility(Notification.VISIBILITY_PUBLIC)
                    .build();

            NotificationManager nm = c.getSystemService(NotificationManager.class);
            if (nm != null) {
                nm.notify((int) (System.currentTimeMillis() % 10000), n);
            }
        } else if (Reminders.ACTION.equals(action)) {
            Reminders.deliver(c, i.getIntExtra("id", -1), i.getLongExtra("when", 0));
        } else if (Intent.ACTION_BOOT_COMPLETED.equals(action) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)
                || Intent.ACTION_TIME_CHANGED.equals(action) || Intent.ACTION_TIMEZONE_CHANGED.equals(action)) {
            Reminders.refresh(c, true);
        }
    }
}
