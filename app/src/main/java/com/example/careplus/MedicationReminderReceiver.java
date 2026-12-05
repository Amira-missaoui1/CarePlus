package com.example.careplus;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

/** Receives a medication alarm, displays its notification, then schedules tomorrow's alarm. */
public class MedicationReminderReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {

        if (intent == null
                || !MedicationReminderScheduler.ACTION_MEDICATION_REMINDER
                .equals(intent.getAction())) {
            return;
        }

        long medicationId = intent.getLongExtra(
                MedicationReminderScheduler.EXTRA_MEDICATION_ID, -1);
        String reminderTime = intent.getStringExtra(
                MedicationReminderScheduler.EXTRA_REMINDER_TIME);

        if (medicationId <= 0 || reminderTime == null) {
            return;
        }

        DatabaseHelper helper = new DatabaseHelper(context.getApplicationContext());
        SQLiteDatabase db = helper.getReadableDatabase();

        String sql = "SELECT m.user_id, m.medication_name, m.dosage " +
                "FROM medications m " +
                "INNER JOIN medication_reminder_times r " +
                "ON r.medication_id = m.id " +
                "WHERE m.id = ? AND r.reminder_time = ?";

        try (Cursor cursor = db.rawQuery(
                sql,
                new String[]{String.valueOf(medicationId), reminderTime})) {

            // The medication/time may have been deleted or changed after this alarm was set.
            if (!cursor.moveToFirst()) {
                return;
            }

            long userId = cursor.getLong(0);
            String medicationName = cursor.getString(1);
            String dosage = cursor.getString(2);

            MedicationNotificationHelper.showMedicationReminder(
                    context,
                    medicationId,
                    userId,
                    medicationName,
                    dosage,
                    reminderTime
            );
        }

        // Schedule the next daily occurrence, even if notifications are currently disabled.
        MedicationReminderScheduler.scheduleReminder(
                context, medicationId, reminderTime);
    }
}
