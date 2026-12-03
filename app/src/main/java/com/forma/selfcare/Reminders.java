package com.forma.selfcare;

import android.Manifest;
import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;

final class Reminders {
    static final String ACTION = "com.forma.selfcare.REMINDER";
    static final String CHANNEL = "forma_daily";
    static final String[] NAMES = {"Morning care", "Movement", "Evening reset", "Weekly reflection"};
    static final int[] DEFAULTS = {480, 1080, 1290, 1140};
    static final int TEST_ID = 799;
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("forma_private", Context.MODE_PRIVATE); }
    static boolean enabled(Context c, int id) { return prefs(c).getBoolean("reminder_on_" + id, false); }
    static int minute(Context c, int id) { return prefs(c).getInt("reminder_min_" + id, DEFAULTS[id]); }
    static NotificationManager manager(Context c) { return c.getSystemService(NotificationManager.class); }
    static void channel(Context c) {
        NotificationChannel ch = new NotificationChannel(CHANNEL, "Daily wellness reminders", NotificationManager.IMPORTANCE_DEFAULT);
        ch.setDescription("Optional routine prompts; no private measurements or photos.");
        ch.setLockscreenVisibility(Notification.VISIBILITY_PRIVATE);
        manager(c).createNotificationChannel(ch);
    }
    static boolean allowed(Context c) {
        channel(c);
        return (Build.VERSION.SDK_INT < 33 || c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)
            && manager(c).areNotificationsEnabled()
            && manager(c).getNotificationChannel(CHANNEL).getImportance() != NotificationManager.IMPORTANCE_NONE;
    }
    private static PendingIntent alarm(Context c, int id, long when) {
        Intent i = new Intent(c, ReminderReceiver.class).setAction(ACTION).putExtra("id", id).putExtra("when", when);
        return PendingIntent.getBroadcast(c, 100 + id, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
    static void cancel(Context c, int id) {
        c.getSystemService(AlarmManager.class).cancel(alarm(c, id, 0));
        prefs(c).edit().remove("reminder_due_" + id).apply();
        manager(c).cancel(700 + id);
    }
    static void cancelAll(Context c) {
        for (int i=0; i<NAMES.length; i++) cancel(c,i);
        manager(c).cancel(TEST_ID);
    }
    static void schedule(Context c, int id) {
        if (!enabled(c,id) || !allowed(c)) { cancel(c,id); return; }
        ZonedDateTime now = ZonedDateTime.now();
        long due = ReminderTimes.next(now, minute(c,id));
        if (id == 3) {
            ZonedDateTime candidate = Instant.ofEpochMilli(due).atZone(now.getZone());
            while (candidate.getDayOfWeek().getValue() != 7) candidate = candidate.plusDays(1);
            due = candidate.toInstant().toEpochMilli();
        }
        prefs(c).edit().putLong("reminder_due_" + id, due).apply();
        c.getSystemService(AlarmManager.class).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, due, alarm(c,id,due));
    }
    static void refresh(Context c, boolean force) {
        for (int i=0; i<NAMES.length; i++) {
            if (!enabled(c,i) || !allowed(c)) { cancel(c,i); continue; }
            long due = prefs(c).getLong("reminder_due_" + i, 0);
            if (force || due == 0 || due < System.currentTimeMillis() - 4L*60*60*1000) schedule(c,i);
        }
    }
    static boolean complete(Context c, int id, LocalDate date) {
        SharedPreferences p = prefs(c);
        String k = "habit:" + date + ":";
        if (id==0) return p.getBoolean(k+"0",false) && p.getBoolean(k+"1",false);
        if (id==1) return p.getBoolean(k+"3",false);
        if (id==2) return p.getBoolean(k+"4",false) && p.getBoolean(k+"5",false);
        return false;
    }
    static void deliver(Context c, int id, long due) {
        if (id<0 || id>=NAMES.length || !enabled(c,id)) return;
        SharedPreferences p=prefs(c);
        if (p.getLong("reminder_due_" + id, 0)!=due) return;
        LocalDate today=LocalDate.now();
        boolean timely = due>0 && Instant.ofEpochMilli(due).atZone(ZoneId.systemDefault()).toLocalDate().equals(today)
                && System.currentTimeMillis() - due < 4L*60*60*1000;
        if (allowed(c) && timely && !complete(c,id,today) && !today.toString().equals(p.getString("reminder_sent_" + id,""))) {
            String[] messages={"A moment for your morning routine.", "Make time for movement or recovery.", "Take a moment to wind down.", "Reflect on your week at your own pace."};
            if (post(c,700+id,NAMES[id],messages[id],id==1?"Train":id==3?"Progress":"Today"))
                p.edit().putString("reminder_sent_" + id,today.toString()).apply();
        }
        schedule(c,id);
    }
    static boolean test(Context c) { return post(c,TEST_ID,"Forma reminders","Notifications are working.","Today"); }
    private static boolean post(Context c,int id,String title,String body,String tab) {
        if (!allowed(c)) return false;
        Intent i=new Intent(c,MainActivity.class).setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra("open_tab",tab);
        PendingIntent open=PendingIntent.getActivity(c,id,i,PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification n=new Notification.Builder(c,CHANNEL).setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title).setContentText(body).setContentIntent(open)
                .setAutoCancel(true).setVisibility(Notification.VISIBILITY_PRIVATE).build();
        try { manager(c).notify(id,n); return true; } catch(SecurityException e) { return false; }
    }
}
