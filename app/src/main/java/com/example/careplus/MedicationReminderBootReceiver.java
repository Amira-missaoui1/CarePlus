package com.example.careplus;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Restores daily medication reminders after reboot or a system time change. */
public class MedicationReminderBootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) {
            return;
        }

        String action = intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(action)
                || Intent.ACTION_TIME_CHANGED.equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action)
                || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)
                || "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
                .equals(action)) {

            MedicationReminderScheduler.scheduleAllReminders(context);
        }
    }
}
