package com.example.careplus;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.os.Build;

import java.util.Calendar;

/** Schedules one daily alarm for each saved medication reminder time. */
public final class MedicationReminderScheduler {

    static final String ACTION_MEDICATION_REMINDER =
            "com.example.careplus.ACTION_MEDICATION_REMINDER";
    static final String EXTRA_MEDICATION_ID = "MEDICATION_ID";
    static final String EXTRA_REMINDER_TIME = "REMINDER_TIME";

    private MedicationReminderScheduler() {
    }

    /** Schedule all saved reminder times for one medication. */
    public static void scheduleRemindersForMedication(
            Context context, long medicationId) {

        if (context == null || medicationId <= 0) {
            return;
        }

        DatabaseHelper helper = new DatabaseHelper(context.getApplicationContext());
        SQLiteDatabase db = helper.getReadableDatabase();

        try (Cursor cursor = db.query(
                "medication_reminder_times",
                new String[]{"reminder_time"},
                "medication_id = ?",
                new String[]{String.valueOf(medicationId)},
                null,
                null,
                "reminder_time ASC")) {

            while (cursor.moveToNext()) {
                scheduleReminder(context, medicationId, cursor.getString(0));
            }
        }
    }

    /** Cancel every currently saved alarm for a medication. Call before editing/deleting its times. */
    public static void cancelRemindersForMedication(
            Context context, long medicationId) {

        if (context == null || medicationId <= 0) {
            return;
        }

        DatabaseHelper helper = new DatabaseHelper(context.getApplicationContext());
        SQLiteDatabase db = helper.getReadableDatabase();

        try (Cursor cursor = db.query(
                "medication_reminder_times",
                new String[]{"reminder_time"},
                "medication_id = ?",
                new String[]{String.valueOf(medicationId)},
                null,
                null,
                null)) {

            while (cursor.moveToNext()) {
                cancelReminder(context, medicationId, cursor.getString(0));
            }
        }
    }

    /** Rebuild alarms for every medication, for example after device reboot. */
    public static void scheduleAllReminders(Context context) {

        if (context == null) {
            return;
        }

        DatabaseHelper helper = new DatabaseHelper(context.getApplicationContext());
        SQLiteDatabase db = helper.getReadableDatabase();

        String sql = "SELECT r.medication_id, r.reminder_time " +
                "FROM medication_reminder_times r " +
                "INNER JOIN medications m ON m.id = r.medication_id " +
                "ORDER BY r.medication_id, r.reminder_time";

        try (Cursor cursor = db.rawQuery(sql, null)) {
            while (cursor.moveToNext()) {
                long medicationId = cursor.getLong(0);
                String reminderTime = cursor.getString(1);
                scheduleReminder(context, medicationId, reminderTime);
            }
        }
    }

    /** Schedule the next occurrence of a daily HH:mm reminder. */
    public static void scheduleReminder(
            Context context, long medicationId, String reminderTime) {

        if (context == null || medicationId <= 0 || reminderTime == null) {
            return;
        }

        String[] parts = reminderTime.split(":");
        if (parts.length != 2) {
            return;
        }

        final int hour;
        final int minute;
        try {
            hour = Integer.parseInt(parts[0]);
            minute = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            return;
        }

        if (hour < 0 || hour > 23 || minute < 0 || minute > 59) {
            return;
        }

        Calendar nextAlarm = Calendar.getInstance();
        nextAlarm.set(Calendar.HOUR_OF_DAY, hour);
        nextAlarm.set(Calendar.MINUTE, minute);
        nextAlarm.set(Calendar.SECOND, 0);
        nextAlarm.set(Calendar.MILLISECOND, 0);

        // If today's time has passed, schedule the reminder for tomorrow.
        if (nextAlarm.getTimeInMillis() <= System.currentTimeMillis()) {
            nextAlarm.add(Calendar.DAY_OF_YEAR, 1);
        }

        AlarmManager alarmManager =
                (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            return;
        }

        PendingIntent pendingIntent = createPendingIntent(
                context, medicationId, reminderTime);

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                // Exact alarms require the user's special "Alarms & reminders" access.
                // Fall back to an inexact alarm when that access is not granted.
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            nextAlarm.getTimeInMillis(),
                            pendingIntent
                    );
                } else {
                    alarmManager.setAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            nextAlarm.getTimeInMillis(),
                            pendingIntent
                    );
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        nextAlarm.getTimeInMillis(),
                        pendingIntent
                );
            } else {
                alarmManager.setExact(
                        AlarmManager.RTC_WAKEUP,
                        nextAlarm.getTimeInMillis(),
                        pendingIntent
                );
            }
        } catch (SecurityException e) {
            // If exact-alarm access was revoked between checking and scheduling,
            // use an inexact alarm instead of crashing the app.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        nextAlarm.getTimeInMillis(),
                        pendingIntent
                );
            } else {
                alarmManager.set(
                        AlarmManager.RTC_WAKEUP,
                        nextAlarm.getTimeInMillis(),
                        pendingIntent
                );
            }
        }
    }

    /** Cancel a single medication/time alarm. */
    public static void cancelReminder(
            Context context, long medicationId, String reminderTime) {

        if (context == null || medicationId <= 0 || reminderTime == null) {
            return;
        }

        AlarmManager alarmManager =
                (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            return;
        }

        PendingIntent pendingIntent = createPendingIntent(
                context, medicationId, reminderTime);
        alarmManager.cancel(pendingIntent);
        pendingIntent.cancel();
    }

    private static PendingIntent createPendingIntent(
            Context context, long medicationId, String reminderTime) {

        Intent intent = new Intent(context, MedicationReminderReceiver.class);
        intent.setAction(ACTION_MEDICATION_REMINDER);
        intent.setData(Uri.parse(
                "careplus://medication-reminder/" + medicationId + "/" + reminderTime));
        intent.putExtra(EXTRA_MEDICATION_ID, medicationId);
        intent.putExtra(EXTRA_REMINDER_TIME, reminderTime);

        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }

        return PendingIntent.getBroadcast(context, 0, intent, flags);
    }
}
