
package com.example.careplus;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

public class AppointmentReminderWorker extends Worker {

    // Input data keys
    public static final String KEY_APPOINTMENT_ID = "appointment_id";
    public static final String KEY_USER_ID = "user_id";
    public static final String KEY_DOCTOR_NAME = "doctor_name";
    public static final String KEY_APPOINTMENT_DATE = "appointment_date";
    public static final String KEY_APPOINTMENT_TIME = "appointment_time";

    // Constructor
    public AppointmentReminderWorker(
            @NonNull Context context,
            @NonNull WorkerParameters workerParams) {

        super(context, workerParams);
    }

    // Work executed automatically by Android
    @NonNull
    @Override
    public Result doWork() {

        // Retrieve appointment information
        long appointmentId = getInputData().getLong(
                KEY_APPOINTMENT_ID, -1
        );

        long userId = getInputData().getLong(
                KEY_USER_ID, -1
        );

        String doctorName = getInputData().getString(
                KEY_DOCTOR_NAME
        );

        String date = getInputData().getString(
                KEY_APPOINTMENT_DATE
        );

        String time = getInputData().getString(
                KEY_APPOINTMENT_TIME
        );

        // Verify received information
        if (appointmentId <= 0 ||
                userId <= 0 ||
                doctorName == null ||
                date == null ||
                time == null) {

            return Result.failure();
        }

        // Display appointment reminder
        NotificationHelper.showAppointmentReminder(
                getApplicationContext(),
                appointmentId,
                userId,
                doctorName,
                date,
                time
        );

        return Result.success();
    }
}
