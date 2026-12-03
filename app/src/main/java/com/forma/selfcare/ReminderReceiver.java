package com.forma.selfcare;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public final class ReminderReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        String action=i.getAction();
        if (Reminders.ACTION.equals(action)) Reminders.deliver(c,i.getIntExtra("id",-1),i.getLongExtra("when",0));
        else if (Intent.ACTION_BOOT_COMPLETED.equals(action) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)
                || Intent.ACTION_TIME_CHANGED.equals(action) || Intent.ACTION_TIMEZONE_CHANGED.equals(action))
            Reminders.refresh(c,true);
    }
}
