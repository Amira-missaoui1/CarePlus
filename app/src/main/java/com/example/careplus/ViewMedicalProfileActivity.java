
package com.example.careplus;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.graphics.Typeface;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Button;
import android.widget.Toast;
import android.app.AlertDialog;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

public class ViewMedicalProfileActivity extends AppCompatActivity {

    private DatabaseHelper databaseHelper;
    private long userId;
    private LinearLayout profileContainer;
    private LinearLayout currentSection;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_view_medical_profile);

        userId = getIntent().getLongExtra("USER_ID", -1);
        databaseHelper = new DatabaseHelper(this);

        profileContainer = findViewById(R.id.profileContainer);

        Button btnBack = findViewById(R.id.btnBack);
        Button btnEditProfile = findViewById(R.id.btnEditProfile);
        Button btnDeleteProfile = findViewById(R.id.btnDeleteProfile);

        btnBack.setOnClickListener(v -> finish());

        // Edit Profile
        btnEditProfile.setOnClickListener(v -> {

            Intent intent = new Intent(
                    ViewMedicalProfileActivity.this,
                    EditMedicalProfileActivity.class
            );

            intent.putExtra("USER_ID", userId);
            startActivity(intent);
        });

        // Delete Profile
        btnDeleteProfile.setOnClickListener(v -> showDeleteConfirmation());

        if (userId == -1) {

            Toast.makeText(
                    this,
                    "User not found.",
                    Toast.LENGTH_LONG
            ).show();

            finish();
            return;
        }

        displayMedicalProfile();
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (profileContainer != null && userId != -1) {
            profileContainer.removeAllViews();
            currentSection = null;
            displayMedicalProfile();
        }
    }

    // Display delete confirmation dialog
    private void showDeleteConfirmation() {

        new AlertDialog.Builder(this)
                .setTitle("Delete Medical Profile")
                .setMessage(
                        "Are you sure you want to delete your medical profile?\n\n" +
                                "All your medical information and medications will be permanently deleted. " +
                                "Your user account will not be affected."
                )
                .setPositiveButton("Delete", (dialog, which) -> {
                    deleteProfile();
                })
                .setNegativeButton("Cancel", (dialog, which) -> {
                    dialog.dismiss();
                })
                .setCancelable(true)
                .show();
    }

    // Delete the medical profile
    private void deleteProfile() {

        boolean deleted = databaseHelper.deleteMedicalProfile(userId);

        if (deleted) {

            Toast.makeText(
                    this,
                    "Medical profile deleted successfully!",
                    Toast.LENGTH_LONG
            ).show();

            // Return to the existing HomeActivity
            finish();

        } else {

            Toast.makeText(
                    this,
                    "Unable to delete medical profile.",
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    // Convert dp to pixels
    private int dpToPx(int dp) {
        return (int) (dp * getResources()
                .getDisplayMetrics().density);
    }

    // Create a white card for each section
    private void addSection(String title) {

        currentSection = new LinearLayout(this);
        currentSection.setOrientation(LinearLayout.VERTICAL);

        currentSection.setPadding(
                dpToPx(20),
                dpToPx(18),
                dpToPx(20),
                dpToPx(18)
        );

        currentSection.setBackgroundResource(
                R.drawable.profile_card_background
        );

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        cardParams.bottomMargin = dpToPx(16);

        profileContainer.addView(currentSection, cardParams);

        TextView heading = new TextView(this);
        heading.setText(title);
        heading.setTextSize(19);

        heading.setTextColor(
                ContextCompat.getColor(this, R.color.careplus_blue)
        );

        heading.setTypeface(null, Typeface.BOLD);
        heading.setPadding(0, 0, 0, dpToPx(12));

        currentSection.addView(heading);
    }

    // Display a label and its value
    private void addInfo(String label, String value) {

        if (currentSection == null) return;

        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);

        item.setPadding(
                0,
                dpToPx(8),
                0,
                dpToPx(10)
        );

        TextView labelView = new TextView(this);
        labelView.setText(label);
        labelView.setTextSize(13);

        labelView.setTextColor(
                ContextCompat.getColor(this, R.color.gray_text)
        );

        TextView valueView = new TextView(this);

        valueView.setText(
                value == null || value.trim().isEmpty()
                        ? "Not provided"
                        : value
        );

        valueView.setTextSize(16);

        valueView.setTextColor(
                ContextCompat.getColor(this, R.color.dark_text)
        );

        valueView.setTypeface(null, Typeface.BOLD);
        valueView.setPadding(0, dpToPx(3), 0, 0);

        item.addView(labelView);
        item.addView(valueView);

        currentSection.addView(item);
    }

    // Format height and weight
    private String formatMeasurement(String value, String unit) {

        if (value == null || value.trim().isEmpty()) {
            return "Not provided";
        }

        return value + unit;
    }

    // Display all medical profile information
    private void displayMedicalProfile() {

        Cursor cursor = databaseHelper.getMedicalProfile(userId);

        if (cursor == null) {
            showProfileNotFound();
            return;
        }

        try {

            if (!cursor.moveToFirst()) {
                showProfileNotFound();
                return;
            }

            // BASIC INFORMATION
            addSection("Basic Information");

            addInfo(
                    "Date of Birth",
                    cursor.getString(
                            cursor.getColumnIndexOrThrow("date_of_birth")
                    )
            );

            addInfo(
                    "Height",
                    formatMeasurement(
                            cursor.getString(
                                    cursor.getColumnIndexOrThrow("height")
                            ),
                            " cm"
                    )
            );

            addInfo(
                    "Weight",
                    formatMeasurement(
                            cursor.getString(
                                    cursor.getColumnIndexOrThrow("weight")
                            ),
                            " kg"
                    )
            );

            addInfo(
                    "Blood Group",
                    cursor.getString(
                            cursor.getColumnIndexOrThrow("blood_group")
                    )
            );

            // MEDICAL HISTORY
            addSection("Medical History");

            addInfo(
                    "Allergies",
                    cursor.getString(
                            cursor.getColumnIndexOrThrow("allergies")
                    )
            );

            addInfo(
                    "Chronic Conditions",
                    cursor.getString(
                            cursor.getColumnIndexOrThrow("chronic_conditions")
                    )
            );

            addInfo(
                    "Previous Surgeries",
                    cursor.getString(
                            cursor.getColumnIndexOrThrow("previous_surgeries")
                    )
            );

            // EMERGENCY CONTACT
            addSection("Emergency Contact");

            addInfo(
                    "Name",
                    cursor.getString(
                            cursor.getColumnIndexOrThrow("emergency_name")
                    )
            );

            addInfo(
                    "Phone",
                    cursor.getString(
                            cursor.getColumnIndexOrThrow("emergency_phone")
                    )
            );

            addInfo(
                    "Relationship",
                    cursor.getString(
                            cursor.getColumnIndexOrThrow("emergency_relationship")
                    )
            );

        } finally {
            cursor.close();
        }

        // MEDICATIONS
        displayMedications();
    }

    // Display all medications belonging to this user
    private void displayMedications() {

        addSection("Medications");

        Cursor medicationCursor =
                databaseHelper.getMedications(userId);

        if (medicationCursor == null) {
            addInfo("Medications", "Unable to load medications");
            return;
        }

        try {

            if (medicationCursor.moveToFirst()) {

                int count = 1;

                do {

                    addInfo(
                            "Medication " + count,
                            medicationCursor.getString(
                                    medicationCursor.getColumnIndexOrThrow(
                                            "medication_name"
                                    )
                            )
                    );

                    addInfo(
                            "Dosage",
                            medicationCursor.getString(
                                    medicationCursor.getColumnIndexOrThrow(
                                            "dosage"
                                    )
                            )
                    );

                    addInfo(
                            "Frequency",
                            medicationCursor.getString(
                                    medicationCursor.getColumnIndexOrThrow(
                                            "frequency"
                                    )
                            )
                    );

                    count++;

                } while (medicationCursor.moveToNext());

            } else {

                addInfo(
                        "Medications",
                        "No medications registered"
                );
            }

        } finally {
            medicationCursor.close();
        }
    }

    // Handle missing medical profile
    private void showProfileNotFound() {

        Toast.makeText(
                this,
                "No medical profile found.",
                Toast.LENGTH_LONG
        ).show();

        finish();
    }
}
