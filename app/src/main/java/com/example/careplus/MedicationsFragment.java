package com.example.careplus;

import android.Manifest;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.content.ContentValues;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Locale;

public class MedicationsFragment extends Fragment {

    private EditText etMedicationName, etDosage;
    private Spinner spinnerFrequency;
    private LinearLayout medicationsListContainer;
    private LinearLayout selectedReminderTimesContainer;
    private TextView tvNoReminderTimes;
    private ScrollView scrollViewMedications;
    private Button btnAdd;
    private Button btnAddReminderTime;
    private ActivityResultLauncher<String> notificationPermissionLauncher;

    private DatabaseHelper databaseHelper;

    private long userId;
    private long editingMedicationId = -1;

    // The selected daily reminder times for the medication currently in the form.
    private final ArrayList<String> selectedReminderTimes = new ArrayList<>();

    public MedicationsFragment() {
        // Required empty public constructor
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        notificationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(), isGranted -> {
                    if (isGranted && isAdded()) {
                        requestExactAlarmAccessIfNeeded();
                    } else if (isAdded()) {
                        Toast.makeText(
                                requireContext(),
                                "Notifications are disabled. You can enable them in app settings.",
                                Toast.LENGTH_LONG
                        ).show();
                    }
                }
        );
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_medications,
                container,
                false
        );

        // Initialize form views.
        etMedicationName = view.findViewById(R.id.etMedicationName);
        etDosage = view.findViewById(R.id.etDosage);
        spinnerFrequency = view.findViewById(R.id.spinnerFrequency);
        medicationsListContainer = view.findViewById(R.id.medicationsListContainer);
        selectedReminderTimesContainer =
                view.findViewById(R.id.selectedReminderTimesContainer);
        tvNoReminderTimes = view.findViewById(R.id.tvNoReminderTimes);
        scrollViewMedications = view.findViewById(R.id.scrollViewMedications);

        btnAdd = view.findViewById(R.id.btnAddMedication);
        btnAddReminderTime = view.findViewById(R.id.btnAddReminderTime);

        Button btnPrevious = view.findViewById(R.id.btnPreviousMedications);
        Button btnNext = view.findViewById(R.id.btnNextMedications);

        databaseHelper = new DatabaseHelper(requireContext());

        // Get the logged-in user's ID from MyMedicationsActivity.
        userId = requireActivity()
                .getIntent()
                .getLongExtra("USER_ID", -1);

        if (userId <= 0) {
            Toast.makeText(
                    requireContext(),
                    "User not found. Please log in again.",
                    Toast.LENGTH_SHORT
            ).show();
            return view;
        }

        // My Medications is independent from the My Profile workflow.
        if (btnPrevious != null) {
            btnPrevious.setVisibility(View.GONE);
        }
        if (btnNext != null) {
            btnNext.setVisibility(View.GONE);
        }

        setupFrequencySpinner();
        refreshSelectedReminderTimes();
        loadMedications();

        // Restore alarms that may have been cleared by an app/device restart.
        MedicationReminderScheduler.scheduleAllReminders(requireContext());

        btnAddReminderTime.setOnClickListener(v -> showReminderTimePicker());
        btnAdd.setOnClickListener(v -> saveMedication());

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (databaseHelper != null && userId > 0) {
            // If exact-alarm access was granted in Settings, this replaces fallback alarms.
            MedicationReminderScheduler.scheduleAllReminders(requireContext());
        }
    }

    private void requestReminderPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(
                requireContext(), Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
        } else {
            requestExactAlarmAccessIfNeeded();
        }
    }

    private void requestExactAlarmAccessIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return;
        }

        AlarmManager alarmManager = (AlarmManager) requireContext().getSystemService(
                Context.ALARM_SERVICE);
        if (alarmManager == null || alarmManager.canScheduleExactAlarms()) {
            return;
        }

        SharedPreferences preferences = requireContext().getSharedPreferences(
                "medication_reminder_preferences", 0);
        if (preferences.getBoolean("exact_alarm_prompt_shown", false)) {
            return;
        }
        preferences.edit().putBoolean("exact_alarm_prompt_shown", true).apply();

        new AlertDialog.Builder(requireContext())
                .setTitle("Precise medication reminders")
                .setMessage(
                        "To receive reminders close to the times you selected, " +
                                "allow CarePlus to schedule exact alarms. If you skip this, " +
                                "Android may deliver reminders later than the selected time."
                )
                .setPositiveButton("Open settings", (dialog, which) -> {
                    Intent settingsIntent = new Intent(
                            Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                            Uri.parse("package:" + requireContext().getPackageName())
                    );
                    try {
                        startActivity(settingsIntent);
                    } catch (Exception e) {
                        Toast.makeText(
                                requireContext(),
                                "Open Settings > Apps > CarePlus > Alarms & reminders.",
                                Toast.LENGTH_LONG
                        ).show();
                    }
                })
                .setNegativeButton("Use approximate reminders", null)
                .show();
    }

    // =====================================================
    // FREQUENCY SPINNER
    // =====================================================

    private void setupFrequencySpinner() {

        String[] frequencies = {
                "Select frequency",
                "Once a day",
                "Twice a day",
                "Three times a day",

        };

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                frequencies
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerFrequency.setAdapter(adapter);
    }

    // Return the exact number of reminder times required by fixed frequencies.
    // A value of -1 means that the user can choose a flexible number of times.
    private int getRequiredReminderCount() {

        if (spinnerFrequency == null || spinnerFrequency.getSelectedItem() == null) {
            return -1;
        }

        String frequency = spinnerFrequency.getSelectedItem().toString();

        switch (frequency) {
            case "Once a day":
                return 1;
            case "Twice a day":
                return 2;
            case "Three times a day":
                return 3;
            default:
                // As prescribed and Other allow a flexible number of times.
                return -1;
        }
    }

    // =====================================================
    // SELECT DAILY REMINDER TIMES
    // =====================================================

    private void showReminderTimePicker() {

        int requiredCount = getRequiredReminderCount();
        if (requiredCount > 0 && selectedReminderTimes.size() >= requiredCount) {
            Toast.makeText(
                    requireContext(),
                    "This frequency requires exactly " + requiredCount
                            + (requiredCount == 1 ? " reminder time." : " reminder times."),
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        Calendar calendar = Calendar.getInstance();
        int currentHour = calendar.get(Calendar.HOUR_OF_DAY);
        int currentMinute = calendar.get(Calendar.MINUTE);

        TimePickerDialog timePickerDialog = new TimePickerDialog(
                requireContext(),
                (timePicker, hourOfDay, minute) -> {

                    String selectedTime = String.format(
                            Locale.US,
                            "%02d:%02d",
                            hourOfDay,
                            minute
                    );

                    if (selectedReminderTimes.contains(selectedTime)) {
                        Toast.makeText(
                                requireContext(),
                                "This reminder time has already been added.",
                                Toast.LENGTH_SHORT
                        ).show();
                        return;
                    }

                    selectedReminderTimes.add(selectedTime);
                    Collections.sort(selectedReminderTimes);
                    refreshSelectedReminderTimes();
                },
                currentHour,
                currentMinute,
                true
        );

        timePickerDialog.setTitle("Choose reminder time");
        timePickerDialog.show();
    }

    // Display selected times. Tapping a time removes it from the current form.
    private void refreshSelectedReminderTimes() {

        if (selectedReminderTimesContainer == null || tvNoReminderTimes == null) {
            return;
        }

        selectedReminderTimesContainer.removeAllViews();

        tvNoReminderTimes.setVisibility(
                selectedReminderTimes.isEmpty() ? View.VISIBLE : View.GONE
        );

        for (String reminderTime : selectedReminderTimes) {

            TextView timeChip = new TextView(requireContext());
            timeChip.setText(reminderTime + "     ×");
            timeChip.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.careplus_blue)
            );
            timeChip.setTextSize(14);
            timeChip.setGravity(Gravity.CENTER_VERTICAL);
            timeChip.setPadding(dp(14), dp(9), dp(14), dp(9));
            timeChip.setContentDescription(
                    "Reminder at " + reminderTime + ". Tap to remove."
            );

            GradientDrawable background = new GradientDrawable();
            background.setColor(Color.rgb(234, 244, 248));
            background.setCornerRadius(dp(18));
            timeChip.setBackground(background);

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            params.setMargins(0, 0, 0, dp(8));
            timeChip.setLayoutParams(params);

            timeChip.setOnClickListener(v -> {
                selectedReminderTimes.remove(reminderTime);
                refreshSelectedReminderTimes();
            });

            selectedReminderTimesContainer.addView(timeChip);
        }
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    // =====================================================
    // SAVE OR UPDATE MEDICATION AND ITS REMINDER TIMES
    // =====================================================

    private void saveMedication() {

        String name = etMedicationName.getText().toString().trim();
        String dosage = etDosage.getText().toString().trim();

        if (name.isEmpty()) {
            etMedicationName.setError("Enter medication name");
            etMedicationName.requestFocus();
            return;
        }

        if (dosage.isEmpty()) {
            etDosage.setError("Enter prescribed dosage");
            etDosage.requestFocus();
            return;
        }

        if (spinnerFrequency.getSelectedItemPosition() == 0) {
            Toast.makeText(
                    requireContext(),
                    "Please select a frequency",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        if (selectedReminderTimes.isEmpty()) {
            Toast.makeText(
                    requireContext(),
                    "Please add at least one daily reminder time.",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        String frequency = spinnerFrequency.getSelectedItem().toString();
        int requiredReminderCount = getRequiredReminderCount();

        if (requiredReminderCount > 0
                && selectedReminderTimes.size() != requiredReminderCount) {

            String message;
            if (selectedReminderTimes.size() < requiredReminderCount) {
                int missingCount = requiredReminderCount - selectedReminderTimes.size();
                message = "Please add " + missingCount
                        + (missingCount == 1 ? " more reminder time."
                        : " more reminder times.")
                        + " " + frequency + " requires exactly "
                        + requiredReminderCount + " reminder times.";
            } else {
                int extraCount = selectedReminderTimes.size() - requiredReminderCount;
                message = "Please remove " + extraCount
                        + (extraCount == 1 ? " extra reminder time."
                        : " extra reminder times.")
                        + " " + frequency + " requires exactly "
                        + requiredReminderCount + " reminder times.";
            }

            Toast.makeText(
                    requireContext(),
                    message,
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        ContentValues medicationValues = new ContentValues();
        medicationValues.put("medication_name", name);
        medicationValues.put("dosage", dosage);
        medicationValues.put("frequency", frequency);

        SQLiteDatabase db = databaseHelper.getWritableDatabase();
        boolean success = false;
        long medicationBeingEdited = editingMedicationId;
        long medicationIdForScheduling = -1;

        // Cancel the old alarms before replacing a medication's reminder times.
        if (medicationBeingEdited != -1) {
            MedicationReminderScheduler.cancelRemindersForMedication(
                    requireContext(), medicationBeingEdited);
        }

        // Save the medication and its reminder times together.
        // If an operation fails, the transaction prevents partial data from being saved.
        db.beginTransaction();

        try {
            long medicationId;

            if (editingMedicationId == -1) {
                medicationValues.put("user_id", userId);
                medicationId = db.insert("medications", null, medicationValues);
            } else {
                int updatedRows = db.update(
                        "medications",
                        medicationValues,
                        "id = ? AND user_id = ?",
                        new String[]{
                                String.valueOf(editingMedicationId),
                                String.valueOf(userId)
                        }
                );

                medicationId = updatedRows > 0 ? editingMedicationId : -1;
            }

            if (medicationId != -1) {
                medicationIdForScheduling = medicationId;

                // Replace the previous reminder times with the current selection.
                db.delete(
                        "medication_reminder_times",
                        "medication_id = ?",
                        new String[]{String.valueOf(medicationId)}
                );

                for (String reminderTime : selectedReminderTimes) {
                    ContentValues reminderValues = new ContentValues();
                    reminderValues.put("medication_id", medicationId);
                    reminderValues.put("reminder_time", reminderTime);

                    long reminderResult = db.insert(
                            "medication_reminder_times",
                            null,
                            reminderValues
                    );

                    if (reminderResult == -1) {
                        throw new IllegalStateException(
                                "Unable to save medication reminder time."
                        );
                    }
                }

                db.setTransactionSuccessful();
                success = true;
            }

        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            db.endTransaction();
        }

        if (success) {
            // Activate the saved daily reminder alarms.
            MedicationReminderScheduler.scheduleRemindersForMedication(
                    requireContext(), medicationIdForScheduling);

            String message = medicationBeingEdited == -1
                    ? "Medication saved successfully!"
                    : "Medication updated successfully!";

            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            clearForm();
            loadMedications();
            requestReminderPermissions();
        } else {
            // Restore the previous alarms if an edit did not save successfully.
            if (medicationBeingEdited != -1) {
                MedicationReminderScheduler.scheduleRemindersForMedication(
                        requireContext(), medicationBeingEdited);
            }

            Toast.makeText(
                    requireContext(),
                    "Error saving medication. Please try again.",
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    // =====================================================
    // LOAD MEDICATIONS FROM SQLITE
    // =====================================================

    private void loadMedications() {

        medicationsListContainer.removeAllViews();

        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        try (Cursor cursor = db.query(
                "medications",
                new String[]{
                        "id",
                        "medication_name",
                        "dosage",
                        "frequency"
                },
                "user_id = ?",
                new String[]{String.valueOf(userId)},
                null,
                null,
                "id DESC"
        )) {

            while (cursor.moveToNext()) {
                long id = cursor.getLong(0);
                String name = cursor.getString(1);
                String dosage = cursor.getString(2);
                String frequency = cursor.getString(3);

                displayMedication(id, name, dosage, frequency);
            }
        }
    }

    // Retrieve all reminder times belonging to one medication.
    private ArrayList<String> getReminderTimes(long medicationId) {

        ArrayList<String> reminderTimes = new ArrayList<>();
        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        try (Cursor cursor = db.query(
                "medication_reminder_times",
                new String[]{"reminder_time"},
                "medication_id = ?",
                new String[]{String.valueOf(medicationId)},
                null,
                null,
                "reminder_time ASC"
        )) {
            while (cursor.moveToNext()) {
                reminderTimes.add(cursor.getString(0));
            }
        }

        return reminderTimes;
    }

    // =====================================================
    // DISPLAY MEDICATION CARD
    // =====================================================

    private void displayMedication(
            long id,
            String name,
            String dosage,
            String frequency) {

        LinearLayout card = new LinearLayout(requireContext());
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(20), dp(16), dp(20), dp(16));
        card.setBackgroundResource(R.drawable.home_card_background);

        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        cardParams.setMargins(0, 0, 0, dp(16));
        card.setLayoutParams(cardParams);

        ArrayList<String> reminderTimes = getReminderTimes(id);
        String reminderText = reminderTimes.isEmpty()
                ? "Daily reminders: Not configured"
                : "Daily reminders: " + android.text.TextUtils.join(", ", reminderTimes);

        TextView details = new TextView(requireContext());
        details.setText(
                name
                        + "\nDosage: " + dosage
                        + "\nFrequency: " + frequency
                        + "\n" + reminderText
        );
        details.setTextColor(
                ContextCompat.getColor(requireContext(), R.color.dark_text)
        );
        details.setTextSize(15);

        LinearLayout actions = new LinearLayout(requireContext());
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER_VERTICAL);

        // Edit Button
        Button btnEdit = new Button(requireContext());
        btnEdit.setText("Edit");
        btnEdit.setAllCaps(false);
        btnEdit.setTextColor(Color.WHITE);
        btnEdit.setBackgroundTintList(
                ColorStateList.valueOf(Color.rgb(36, 123, 160))
        );

        LinearLayout.LayoutParams editParams = new LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1
        );
        editParams.setMargins(0, dp(10), dp(6), 0);
        btnEdit.setLayoutParams(editParams);

        // Delete Button
        Button btnDelete = new Button(requireContext());
        btnDelete.setText("Delete");
        btnDelete.setAllCaps(false);
        btnDelete.setTextColor(Color.WHITE);
        btnDelete.setBackgroundTintList(
                ColorStateList.valueOf(Color.rgb(211, 72, 72))
        );

        LinearLayout.LayoutParams deleteParams = new LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1
        );
        deleteParams.setMargins(dp(6), dp(10), 0, 0);
        btnDelete.setLayoutParams(deleteParams);

        actions.addView(btnEdit);
        actions.addView(btnDelete);

        card.addView(details);
        card.addView(actions);
        medicationsListContainer.addView(card);

        // Edit medication and load its saved reminder times into the form.
        btnEdit.setOnClickListener(v -> {

            etMedicationName.setText(name);
            etDosage.setText(dosage);

            @SuppressWarnings("unchecked")
            ArrayAdapter<String> adapter =
                    (ArrayAdapter<String>) spinnerFrequency.getAdapter();

            int position = adapter.getPosition(frequency);
            if (position >= 0) {
                spinnerFrequency.setSelection(position);
            }

            editingMedicationId = id;

            selectedReminderTimes.clear();
            selectedReminderTimes.addAll(getReminderTimes(id));
            Collections.sort(selectedReminderTimes);
            refreshSelectedReminderTimes();

            btnAdd.setText("Update Medication");
            scrollViewMedications.post(() -> scrollViewMedications.smoothScrollTo(0, 0));
        });

        // Delete medication and its reminder times.
        btnDelete.setOnClickListener(v -> {

            SQLiteDatabase db = databaseHelper.getWritableDatabase();
            int result;

            // Cancel this medication's pending alarms before removing its saved times.
            MedicationReminderScheduler.cancelRemindersForMedication(
                    requireContext(), id);

            db.beginTransaction();
            try {
                // Explicit child deletion; ON DELETE CASCADE is also defined in the database.
                db.delete(
                        "medication_reminder_times",
                        "medication_id = ?",
                        new String[]{String.valueOf(id)}
                );

                result = db.delete(
                        "medications",
                        "id = ? AND user_id = ?",
                        new String[]{
                                String.valueOf(id),
                                String.valueOf(userId)
                        }
                );

                if (result > 0) {
                    db.setTransactionSuccessful();
                }
            } finally {
                db.endTransaction();
            }

            if (result > 0) {
                if (editingMedicationId == id) {
                    clearForm();
                }

                Toast.makeText(
                        requireContext(),
                        "Medication deleted successfully!",
                        Toast.LENGTH_SHORT
                ).show();
                loadMedications();
            } else {
                // If deletion failed, restore the medication's alarms.
                MedicationReminderScheduler.scheduleRemindersForMedication(
                        requireContext(), id);

                Toast.makeText(
                        requireContext(),
                        "Error deleting medication",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });
    }

    // =====================================================
    // CLEAR FORM
    // =====================================================

    private void clearForm() {

        etMedicationName.setText("");
        etDosage.setText("");
        spinnerFrequency.setSelection(0);

        selectedReminderTimes.clear();
        refreshSelectedReminderTimes();

        editingMedicationId = -1;
        btnAdd.setText("Add Medication");
    }
}
