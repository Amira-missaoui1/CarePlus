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

/** Creates and displays notifications for daily medication reminders. */
public final class MedicationNotificationHelper {

    private static final String CHANNEL_ID = "careplus_medication_reminders";
    private static final String CHANNEL_NAME = "Medication Reminders";

    private MedicationNotificationHelper() {
    }

    public static void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Daily reminders for medications saved in CarePlus.");

            NotificationManager manager =
                    (NotificationManager) context.getSystemService(
                            Context.NOTIFICATION_SERVICE);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    public static void showMedicationReminder(
            Context context,
            long medicationId,
            long userId,
            String medicationName,
            String dosage,
            String reminderTime) {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        NotificationManagerCompat notificationManager =
                NotificationManagerCompat.from(context);
        if (!notificationManager.areNotificationsEnabled()) {
            return;
        }

        createNotificationChannel(context);

        String content = "Scheduled reminder: " + medicationName;
        if (dosage != null && !dosage.trim().isEmpty()) {
            content += " (" + dosage + ")";
        }
        content += " — " + reminderTime;

        int notificationId = (medicationId + "_" + reminderTime).hashCode()
                & 0x7fffffff;

        Intent openMedications = new Intent(context, MyMedicationsActivity.class);
        openMedications.putExtra("USER_ID", userId);
        openMedications.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        int pendingIntentFlags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            pendingIntentFlags |= PendingIntent.FLAG_IMMUTABLE;
        }

        PendingIntent contentIntent = PendingIntent.getActivity(
                context,
                notificationId,
                openMedications,
                pendingIntentFlags
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(
                context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("Medication reminder")
                .setContentText(content)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(content))
                .setContentIntent(contentIntent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setDefaults(NotificationCompat.DEFAULT_ALL);

        try {
            notificationManager.notify(notificationId, builder.build());
        } catch (SecurityException ignored) {
            // Notification permission may have been revoked while the app was in background.
        }
    }
}
