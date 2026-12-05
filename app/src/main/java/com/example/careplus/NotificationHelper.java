
package com.example.careplus;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

public class NotificationHelper {

    // Notification channel information
    private static final String CHANNEL_ID =
            "careplus_appointment_reminders";

    private static final String CHANNEL_NAME =
            "Appointment Reminders";

    private static final String CHANNEL_DESCRIPTION =
            "Notifications about upcoming medical appointments";

    // Create notification channel
    public static void createNotificationChannel(Context context) {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            NotificationChannel channel =
                    new NotificationChannel(
                            CHANNEL_ID,
                            CHANNEL_NAME,
                            NotificationManager.IMPORTANCE_DEFAULT
                    );

            channel.setDescription(CHANNEL_DESCRIPTION);

            NotificationManager notificationManager =
                    context.getSystemService(NotificationManager.class);

            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }
    }

    // Display appointment reminder notification
    public static void showAppointmentReminder(
            Context context,
            long appointmentId,
            long userId,
            String doctorName,
            String date,
            String time) {

        // Make sure the notification channel exists
        createNotificationChannel(context);

        // Check notification permission on Android 13+
        if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED) {

            return;
        }

        // Open AppointmentsActivity when notification is clicked
        Intent intent = new Intent(
                context,
                AppointmentsActivity.class
        );

        intent.putExtra("USER_ID", userId);

        PendingIntent pendingIntent =
                PendingIntent.getActivity(
                        context,
                        (int) appointmentId,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT |
                                PendingIntent.FLAG_IMMUTABLE
                );

        // Notification title
        String title = "CarePlus - Appointment Reminder";

        // Notification message
        String message =
                "Your appointment with " + doctorName +
                        " is scheduled for " + date +
                        " at " + time + ".";

        // Build notification
        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(context, CHANNEL_ID)
                        .setSmallIcon(android.R.drawable.ic_dialog_info)
                        .setContentTitle(title)
                        .setContentText(message)
                        .setStyle(
                                new NotificationCompat.BigTextStyle()
                                        .bigText(message)
                        )
                        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                        .setCategory(NotificationCompat.CATEGORY_REMINDER)
                        .setAutoCancel(true)
                        .setContentIntent(pendingIntent);

        // Generate a stable notification ID
        int notificationId =
                (int) (appointmentId & 0x7fffffff);

        if (notificationId == 0) {
            notificationId = 1;
        }

        // Display notification
        try {
            NotificationManagerCompat
                    .from(context)
                    .notify(notificationId, builder.build());

        } catch (SecurityException e) {
            e.printStackTrace();
        }
    }
}
