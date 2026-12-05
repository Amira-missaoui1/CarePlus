
package com.example.careplus;

import android.content.Context;
import android.util.Log;

import androidx.work.Data;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public final class AppointmentReminderScheduler {

    // Schedule reminder 24 hours before appointment
    private static final long REMINDER_BEFORE_MILLIS =
            TimeUnit.HOURS.toMillis(24);

    // Test reminder: 1 minute
    private static final long TEST_DELAY_MILLIS =
            TimeUnit.MINUTES.toMillis(1);

    // Unique name for each appointment reminder
    private static final String WORK_PREFIX =
            "careplus_appointment_reminder_";

    // Private constructor
    private AppointmentReminderScheduler() {
    }

    // Schedule the real appointment reminder
    public static boolean scheduleReminder(
            Context context,
            long appointmentId,
            long userId,
            String doctorName,
            String appointmentDate,
            String appointmentTime) {

        if (!isValid(
                appointmentId,
                userId,
                doctorName,
                appointmentDate,
                appointmentTime)) {

            return false;
        }

        try {

            // Convert appointment date and time into milliseconds
            SimpleDateFormat dateFormat =
                    new SimpleDateFormat(
                            "yyyy-MM-dd HH:mm",
                            Locale.US
                    );

            dateFormat.setLenient(false);

            Date appointmentDateTime = dateFormat.parse(
                    appointmentDate + " " + appointmentTime
            );

            if (appointmentDateTime == null) {
                return false;
            }

            // Calculate reminder time: 24 hours before appointment
            long reminderTime =
                    appointmentDateTime.getTime()
                            - REMINDER_BEFORE_MILLIS;

            // Calculate delay from current time
            long delay = Math.max(
                    0,
                    reminderTime - System.currentTimeMillis()
            );

            // Submit reminder to WorkManager
            enqueueReminder(
                    context,
                    appointmentId,
                    userId,
                    doctorName,
                    appointmentDate,
                    appointmentTime,
                    delay
            );

            return true;

        } catch (ParseException e) {

            Log.e(
                    "CarePlusReminder",
                    "Invalid appointment date or time",
                    e
            );

            return false;
        }
    }

    // Schedule a test notification after one minute
    public static boolean scheduleTestReminder(
            Context context,
            long appointmentId,
            long userId,
            String doctorName,
            String appointmentDate,
            String appointmentTime) {

        if (!isValid(
                appointmentId,
                userId,
                doctorName,
                appointmentDate,
                appointmentTime)) {

            return false;
        }

        enqueueReminder(
                context,
                appointmentId,
                userId,
                doctorName,
                appointmentDate,
                appointmentTime,
                TEST_DELAY_MILLIS
        );

        return true;
    }

    // Create and submit the WorkManager request
    private static void enqueueReminder(
            Context context,
            long appointmentId,
            long userId,
            String doctorName,
            String appointmentDate,
            String appointmentTime,
            long delay) {

        // Prepare information for the Worker
        Data inputData = new Data.Builder()
                .putLong(
                        AppointmentReminderWorker.KEY_APPOINTMENT_ID,
                        appointmentId
                )
                .putLong(
                        AppointmentReminderWorker.KEY_USER_ID,
                        userId
                )
                .putString(
                        AppointmentReminderWorker.KEY_DOCTOR_NAME,
                        doctorName
                )
                .putString(
                        AppointmentReminderWorker.KEY_APPOINTMENT_DATE,
                        appointmentDate
                )
                .putString(
                        AppointmentReminderWorker.KEY_APPOINTMENT_TIME,
                        appointmentTime
                )
                .build();

        // Create a one-time work request
        OneTimeWorkRequest reminderRequest =
                new OneTimeWorkRequest.Builder(
                        AppointmentReminderWorker.class
                )
                        .setInputData(inputData)
                        .setInitialDelay(
                                delay,
                                TimeUnit.MILLISECONDS
                        )
                        .build();

        // Create a unique name for this appointment
        String uniqueWorkName =
                WORK_PREFIX + appointmentId;

        // Schedule the reminder
        WorkManager.getInstance(
                context.getApplicationContext()
        ).enqueueUniqueWork(
                uniqueWorkName,
                ExistingWorkPolicy.REPLACE,
                reminderRequest
        );

        Log.d(
                "CarePlusReminder",
                "Reminder scheduled for appointment " + appointmentId
        );
    }

    // Cancel a reminder
    public static void cancelReminder(
            Context context,
            long appointmentId) {

        if (appointmentId <= 0) {
            return;
        }

        String uniqueWorkName =
                WORK_PREFIX + appointmentId;

        WorkManager.getInstance(
                context.getApplicationContext()
        ).cancelUniqueWork(uniqueWorkName);
    }

    // Validate appointment information
    private static boolean isValid(
            long appointmentId,
            long userId,
            String doctorName,
            String date,
            String time) {

        return appointmentId > 0
                && userId > 0
                && doctorName != null
                && !doctorName.trim().isEmpty()
                && date != null
                && !date.trim().isEmpty()
                && time != null
                && !time.trim().isEmpty();
    }
}
