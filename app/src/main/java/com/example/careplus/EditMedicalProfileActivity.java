
package com.example.careplus;

import android.app.AlertDialog;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

public class EditMedicalProfileActivity extends AppCompatActivity {

    private long userId;
    private DatabaseHelper databaseHelper;

    // Basic information
    private EditText dateOfBirth, height, weight;
    private Spinner bloodGroup;

    // Allergies
    private CheckBox cbNoAllergies, cbFoodAllergies;
    private CheckBox cbMedicationAllergies, cbEnvironmentalAllergies;
    private CheckBox cbOtherAllergies;
    private EditText etOtherAllergies;

    // Chronic conditions
    private CheckBox cbNoConditions, cbDiabetes, cbAsthma;
    private CheckBox cbHypertension, cbHeartCondition, cbOtherConditions;
    private EditText etOtherConditions;

    // Previous surgeries
    private RadioGroup rgSurgeries;
    private RadioButton rbNoSurgeries, rbYesSurgeries;
    private EditText etPreviousSurgeries;

    // Medications
    private LinearLayout medicationContainer;
    private Button btnAddMedication;

    private final String[] bloodGroups = {
            "Select blood group",
            "A+", "A-", "B+", "B-",
            "AB+", "AB-", "O+", "O-"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_medical_profile);

        userId = getIntent().getLongExtra("USER_ID", -1);

        if (userId == -1) {
            Toast.makeText(this, "User not found",
                    Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        databaseHelper = new DatabaseHelper(this);

        initializeViews();
        setupSpinners();

        loadMedicalProfile();
        loadMedications();

        btnAddMedication.setOnClickListener(v ->
                showMedicationDialog(-1, "", "", ""));

        Button saveButton = findViewById(R.id.btnSaveChanges);
        saveButton.setOnClickListener(v -> saveChanges());
    }

    // Initialize all views
    private void initializeViews() {

        // Basic information
        dateOfBirth = findViewById(R.id.editDateOfBirth);
        height = findViewById(R.id.editHeight);
        weight = findViewById(R.id.editWeight);
        bloodGroup = findViewById(R.id.editBloodGroup);

        // Allergies
        cbNoAllergies = findViewById(R.id.cbNoAllergies);
        cbFoodAllergies = findViewById(R.id.cbFoodAllergies);
        cbMedicationAllergies = findViewById(R.id.cbMedicationAllergies);
        cbEnvironmentalAllergies = findViewById(R.id.cbEnvironmentalAllergies);
        cbOtherAllergies = findViewById(R.id.cbOtherAllergies);
        etOtherAllergies = findViewById(R.id.etOtherAllergies);

        // Chronic conditions
        cbNoConditions = findViewById(R.id.cbNoConditions);
        cbDiabetes = findViewById(R.id.cbDiabetes);
        cbAsthma = findViewById(R.id.cbAsthma);
        cbHypertension = findViewById(R.id.cbHypertension);
        cbHeartCondition = findViewById(R.id.cbHeartCondition);
        cbOtherConditions = findViewById(R.id.cbOtherConditions);
        etOtherConditions = findViewById(R.id.etOtherConditions);

        // Previous surgeries
        rgSurgeries = findViewById(R.id.rgSurgeries);
        rbNoSurgeries = findViewById(R.id.rbNoSurgeries);
        rbYesSurgeries = findViewById(R.id.rbYesSurgeries);
        etPreviousSurgeries = findViewById(R.id.etPreviousSurgeries);

        // Medications
        medicationContainer = findViewById(R.id.medicationContainer);
        btnAddMedication = findViewById(R.id.btnAddMedication);

        setupCheckboxInteractions();

        rgSurgeries.setOnCheckedChangeListener((group, checkedId) -> {

            if (checkedId == R.id.rbYesSurgeries) {
                etPreviousSurgeries.setVisibility(View.VISIBLE);
            } else {
                etPreviousSurgeries.setVisibility(View.GONE);
                etPreviousSurgeries.setText("");
            }
        });
    }

    // Setup blood group spinner
    private void setupSpinners() {

        ArrayAdapter<String> bloodAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                bloodGroups
        );

        bloodAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        bloodGroup.setAdapter(bloodAdapter);
    }

    // Manage checkbox interactions
    private void setupCheckboxInteractions() {

        // Keep "None" separate from the other allergy choices
        cbNoAllergies.setOnCheckedChangeListener((button, checked) -> {

            if (checked) {
                cbFoodAllergies.setChecked(false);
                cbMedicationAllergies.setChecked(false);
                cbEnvironmentalAllergies.setChecked(false);
                cbOtherAllergies.setChecked(false);
            }
        });

        CheckBox[] allergyChoices = {
                cbFoodAllergies,
                cbMedicationAllergies,
                cbEnvironmentalAllergies,
                cbOtherAllergies
        };

        for (CheckBox choice : allergyChoices) {

            choice.setOnCheckedChangeListener((button, checked) -> {

                if (checked) {
                    cbNoAllergies.setChecked(false);
                }

                if (choice == cbOtherAllergies) {

                    etOtherAllergies.setVisibility(
                            checked ? View.VISIBLE : View.GONE
                    );

                    if (!checked) {
                        etOtherAllergies.setText("");
                    }
                }
            });
        }

        // Keep "None" separate from the other condition choices
        cbNoConditions.setOnCheckedChangeListener((button, checked) -> {

            if (checked) {
                cbDiabetes.setChecked(false);
                cbAsthma.setChecked(false);
                cbHypertension.setChecked(false);
                cbHeartCondition.setChecked(false);
                cbOtherConditions.setChecked(false);
            }
        });

        CheckBox[] conditionChoices = {
                cbDiabetes,
                cbAsthma,
                cbHypertension,
                cbHeartCondition,
                cbOtherConditions
        };

        for (CheckBox choice : conditionChoices) {

            choice.setOnCheckedChangeListener((button, checked) -> {

                if (checked) {
                    cbNoConditions.setChecked(false);
                }

                if (choice == cbOtherConditions) {

                    etOtherConditions.setVisibility(
                            checked ? View.VISIBLE : View.GONE
                    );

                    if (!checked) {
                        etOtherConditions.setText("");
                    }
                }
            });
        }
    }

    // Load all saved profile information
    private void loadMedicalProfile() {

        Cursor cursor = databaseHelper.getMedicalProfile(userId);

        if (cursor == null) return;

        try {
            if (cursor.moveToFirst()) {

                dateOfBirth.setText(getValue(cursor, "date_of_birth"));
                height.setText(getValue(cursor, "height"));
                weight.setText(getValue(cursor, "weight"));

                bloodGroup.setSelection(
                        getPosition(
                                bloodGroups,
                                getValue(cursor, "blood_group")
                        )
                );

                loadAllergies(getValue(cursor, "allergies"));
                loadConditions(getValue(cursor, "chronic_conditions"));
                loadSurgeries(getValue(cursor, "previous_surgeries"));
            }

        } finally {
            cursor.close();
        }
    }

    // Get a value from the database cursor
    private String getValue(Cursor cursor, String column) {

        int index = cursor.getColumnIndexOrThrow(column);
        String value = cursor.getString(index);

        return value == null ? "" : value;
    }

    // Find the position of a value in an array
    private int getPosition(String[] options, String value) {

        for (int i = 1; i < options.length; i++) {

            if (options[i].equalsIgnoreCase(value.trim())) {
                return i;
            }
        }

        return 0;
    }

    // Restore previously selected allergies
    private void loadAllergies(String saved) {

        if (saved == null || saved.trim().isEmpty()) return;

        if (saved.equalsIgnoreCase("No known allergies")) {
            cbNoAllergies.setChecked(true);
            return;
        }

        for (String item : saved.split(",")) {

            String value = item.trim();

            if (value.equalsIgnoreCase("Food allergies")) {
                cbFoodAllergies.setChecked(true);

            } else if (value.equalsIgnoreCase("Medication allergies")) {
                cbMedicationAllergies.setChecked(true);

            } else if (value.equalsIgnoreCase("Environmental allergies")) {
                cbEnvironmentalAllergies.setChecked(true);

            } else if (value.startsWith("Other:")) {
                cbOtherAllergies.setChecked(true);

                etOtherAllergies.setText(
                        value.substring("Other:".length()).trim()
                );
            }
        }
    }

    // Restore previously selected conditions
    private void loadConditions(String saved) {

        if (saved == null || saved.trim().isEmpty()) return;

        if (saved.equalsIgnoreCase("None")) {
            cbNoConditions.setChecked(true);
            return;
        }

        for (String item : saved.split(",")) {

            String value = item.trim();

            if (value.equalsIgnoreCase("Diabetes")) {
                cbDiabetes.setChecked(true);

            } else if (value.equalsIgnoreCase("Asthma")) {
                cbAsthma.setChecked(true);

            } else if (value.equalsIgnoreCase("Hypertension")) {
                cbHypertension.setChecked(true);

            } else if (value.equalsIgnoreCase("Heart condition")) {
                cbHeartCondition.setChecked(true);

            } else if (value.startsWith("Other:")) {
                cbOtherConditions.setChecked(true);

                etOtherConditions.setText(
                        value.substring("Other:".length()).trim()
                );
            }
        }
    }

    // Restore previous surgeries
    private void loadSurgeries(String saved) {

        if (saved == null || saved.trim().isEmpty()
                || saved.equalsIgnoreCase("No")) {

            rgSurgeries.check(R.id.rbNoSurgeries);

        } else {

            rgSurgeries.check(R.id.rbYesSurgeries);
            etPreviousSurgeries.setText(saved);
        }
    }

    // Get selected allergies
    private String getSelectedAllergies() {

        List<String> selected = new ArrayList<>();

        if (cbNoAllergies.isChecked()) {
            return "No known allergies";
        }

        if (cbFoodAllergies.isChecked()) {
            selected.add("Food allergies");
        }

        if (cbMedicationAllergies.isChecked()) {
            selected.add("Medication allergies");
        }

        if (cbEnvironmentalAllergies.isChecked()) {
            selected.add("Environmental allergies");
        }

        if (cbOtherAllergies.isChecked()) {

            String other = etOtherAllergies.getText().toString().trim();

            if (!other.isEmpty()) {
                selected.add("Other: " + other);
            }
        }

        return String.join(", ", selected);
    }

    // Get selected chronic conditions
    private String getSelectedConditions() {

        List<String> selected = new ArrayList<>();

        if (cbNoConditions.isChecked()) {
            return "None";
        }

        if (cbDiabetes.isChecked()) selected.add("Diabetes");
        if (cbAsthma.isChecked()) selected.add("Asthma");
        if (cbHypertension.isChecked()) selected.add("Hypertension");
        if (cbHeartCondition.isChecked()) selected.add("Heart condition");

        if (cbOtherConditions.isChecked()) {

            String other = etOtherConditions.getText().toString().trim();

            if (!other.isEmpty()) {
                selected.add("Other: " + other);
            }
        }

        return String.join(", ", selected);
    }

    // Get selected surgeries
    private String getSelectedSurgeries() {

        if (rgSurgeries.getCheckedRadioButtonId() == R.id.rbNoSurgeries) {
            return "No";
        }

        if (rgSurgeries.getCheckedRadioButtonId() == R.id.rbYesSurgeries) {
            return etPreviousSurgeries.getText().toString().trim();
        }

        return null;
    }

    // Save profile information
    private void saveChanges() {

        String heightText = height.getText().toString()
                .trim().replace(',', '.');

        String weightText = weight.getText().toString()
                .trim().replace(',', '.');

        if (heightText.isEmpty() || weightText.isEmpty()) {

            Toast.makeText(this, "Please enter height and weight",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (bloodGroup.getSelectedItemPosition() == 0) {

            Toast.makeText(this, "Please select your blood group",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        double heightValue;
        double weightValue;

        try {

            heightValue = Double.parseDouble(heightText);
            weightValue = Double.parseDouble(weightText);

            if (heightValue <= 0 || weightValue <= 0) {

                Toast.makeText(this,
                        "Height and weight must be positive",
                        Toast.LENGTH_SHORT).show();
                return;
            }

        } catch (NumberFormatException e) {

            Toast.makeText(this, "Please enter valid height and weight",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        String allergies = getSelectedAllergies();
        String conditions = getSelectedConditions();
        String surgeries = getSelectedSurgeries();

        if (cbOtherAllergies.isChecked()
                && etOtherAllergies.getText().toString().trim().isEmpty()) {

            etOtherAllergies.setError("Please specify other allergies");
            return;
        }

        if (cbOtherConditions.isChecked()
                && etOtherConditions.getText().toString().trim().isEmpty()) {

            etOtherConditions.setError("Please specify other conditions");
            return;
        }

        if (surgeries == null) {

            Toast.makeText(this, "Please select an answer for surgeries",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (rbYesSurgeries.isChecked() && surgeries.isEmpty()) {

            etPreviousSurgeries.setError(
                    "Please describe previous surgeries"
            );
            return;
        }

        boolean basicSaved = databaseHelper.saveBasicInformation(
                userId,
                dateOfBirth.getText().toString().trim(),
                heightValue,
                weightValue,
                bloodGroup.getSelectedItem().toString()
        );

        boolean historySaved = databaseHelper.saveMedicalHistory(
                userId,
                allergies,
                conditions,
                surgeries
        );

        if (basicSaved && historySaved) {

            Toast.makeText(this,
                    "Medical profile updated successfully!",
                    Toast.LENGTH_SHORT).show();

            finish();

        } else {

            Toast.makeText(this,
                    "Update failed. Please try again.",
                    Toast.LENGTH_LONG).show();
        }
    }

    // ---------------- MEDICATIONS ----------------

    // Load saved medications
    private void loadMedications() {

        medicationContainer.removeAllViews();

        Cursor cursor = databaseHelper.getMedications(userId);

        if (cursor == null) return;

        try {

            if (cursor.getCount() == 0) {

                TextView emptyMessage = new TextView(this);
                emptyMessage.setText("No medications added yet.");
                emptyMessage.setTextColor(Color.GRAY);
                emptyMessage.setPadding(8, 12, 8, 12);

                medicationContainer.addView(emptyMessage);
                return;
            }

            while (cursor.moveToNext()) {

                long id = cursor.getLong(
                        cursor.getColumnIndexOrThrow("id")
                );

                String name = getValue(cursor, "medication_name");
                String dosage = getValue(cursor, "dosage");
                String frequency = getValue(cursor, "frequency");

                addMedicationCard(id, name, dosage, frequency);
            }

        } finally {
            cursor.close();
        }
    }

    // Create a medication card
    private void addMedicationCard(
            long id, String name, String dosage, String frequency) {

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(16, 14, 16, 14);

        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.WHITE);
        background.setCornerRadius(18);
        background.setStroke(1, Color.parseColor("#D9E8EF"));

        card.setBackground(background);

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        cardParams.setMargins(0, 8, 0, 8);
        card.setLayoutParams(cardParams);

        TextView nameText = new TextView(this);
        nameText.setText(name);
        nameText.setTextColor(Color.parseColor("#247BA0"));
        nameText.setTextSize(17);
        nameText.setTypeface(null, Typeface.BOLD);

        TextView details = new TextView(this);
        details.setText("Dosage: " + dosage + "\nFrequency: " + frequency);
        details.setTextColor(Color.parseColor("#718096"));
        details.setPadding(0, 6, 0, 10);

        LinearLayout buttons = new LinearLayout(this);

        Button editButton = new Button(this);
        editButton.setText("Edit");
        editButton.setAllCaps(false);

        Button deleteButton = new Button(this);
        deleteButton.setText("Delete");
        deleteButton.setAllCaps(false);

        editButton.setTextColor(Color.WHITE);
        editButton.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(
                        Color.parseColor("#247BA0")
                )
        );

        deleteButton.setTextColor(Color.WHITE);
        deleteButton.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(
                        Color.parseColor("#D9534F")
                )
        );

        LinearLayout.LayoutParams editButtonParams =
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1
                );

        LinearLayout.LayoutParams deleteButtonParams =
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1
                );

        buttons.addView(editButton, editButtonParams);
        buttons.addView(deleteButton, deleteButtonParams);

        card.addView(nameText);
        card.addView(details);
        card.addView(buttons);

        medicationContainer.addView(card);

        editButton.setOnClickListener(v ->
                showMedicationDialog(id, name, dosage, frequency));

        deleteButton.setOnClickListener(v ->
                confirmDeleteMedication(id, name));
    }

    // Add or edit a medication
    private void showMedicationDialog(
            long id, String oldName, String oldDosage, String oldFrequency) {

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(24, 12, 24, 4);

        EditText nameInput = new EditText(this);
        nameInput.setHint("Medication name");
        nameInput.setText(oldName);

        EditText dosageInput = new EditText(this);
        dosageInput.setHint("Dosage");
        dosageInput.setText(oldDosage);

        EditText frequencyInput = new EditText(this);
        frequencyInput.setHint("Frequency");
        frequencyInput.setText(oldFrequency);

        layout.addView(nameInput);
        layout.addView(dosageInput);
        layout.addView(frequencyInput);

        new AlertDialog.Builder(this)
                .setTitle(id == -1 ? "Add Medication" : "Edit Medication")
                .setView(layout)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (dialog, which) -> {

                    String name = nameInput.getText().toString().trim();
                    String dosage = dosageInput.getText().toString().trim();
                    String frequency = frequencyInput.getText().toString().trim();

                    if (name.isEmpty()) {

                        Toast.makeText(this,
                                "Please enter the medication name",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    boolean success;

                    if (id == -1) {

                        success = databaseHelper.addMedication(
                                userId, name, dosage, frequency
                        );

                    } else {

                        success = databaseHelper.updateMedication(
                                id, name, dosage, frequency
                        );
                    }

                    if (success) {

                        loadMedications();

                        Toast.makeText(this,
                                "Medication saved",
                                Toast.LENGTH_SHORT).show();

                    } else {

                        Toast.makeText(this,
                                "Unable to save medication",
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    // Delete a medication after confirmation
    private void confirmDeleteMedication(long id, String name) {

        new AlertDialog.Builder(this)
                .setTitle("Delete Medication")
                .setMessage("Do you want to delete " + name + "?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {

                    if (databaseHelper.deleteMedication(id)) {

                        loadMedications();

                        Toast.makeText(this,
                                "Medication deleted",
                                Toast.LENGTH_SHORT).show();

                    } else {

                        Toast.makeText(this,
                                "Unable to delete medication",
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }
}
