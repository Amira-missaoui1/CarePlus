
package com.example.careplus;

import android.app.DatePickerDialog;
import android.database.Cursor;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class BasicInformationFragment extends Fragment {

    private EditText etDateOfBirth, etHeight, etWeight;
    private Spinner spinnerBloodGroup;
    private Button btnNextBasicInfo;

    private DatabaseHelper databaseHelper;
    private boolean editMode;

    public BasicInformationFragment() {
        // Required empty public constructor
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_basic_information,
                container,
                false
        );

        databaseHelper = new DatabaseHelper(requireContext());

        editMode = ((MedicalProfileActivity) requireActivity())
                .isEditMode();

        etDateOfBirth = view.findViewById(R.id.etDateOfBirth);
        etHeight = view.findViewById(R.id.etHeight);
        etWeight = view.findViewById(R.id.etWeight);

        spinnerBloodGroup = view.findViewById(R.id.spinnerBloodGroup);
        btnNextBasicInfo = view.findViewById(R.id.btnNextBasicInfo);

        etDateOfBirth.setOnClickListener(v -> showDatePicker());

        setupBloodGroupSpinner();

        // Load existing data in UPDATE mode
        if (editMode) {
            loadBasicInformation();
            btnNextBasicInfo.setText("Update & Next");
        }

        btnNextBasicInfo.setOnClickListener(v -> saveBasicInformation());

        return view;
    }

    private void loadBasicInformation() {

        long userId = ((MedicalProfileActivity) requireActivity())
                .getUserId();

        Cursor cursor = databaseHelper.getMedicalProfile(userId);

        if (cursor == null) return;

        try {
            if (cursor.moveToFirst()) {

                etDateOfBirth.setText(
                        cursor.getString(
                                cursor.getColumnIndexOrThrow("date_of_birth")
                        )
                );

                etHeight.setText(
                        cursor.getString(
                                cursor.getColumnIndexOrThrow("height")
                        )
                );

                etWeight.setText(
                        cursor.getString(
                                cursor.getColumnIndexOrThrow("weight")
                        )
                );

                String bloodGroup = cursor.getString(
                        cursor.getColumnIndexOrThrow("blood_group")
                );

                if (bloodGroup != null) {
                    ArrayAdapter adapter =
                            (ArrayAdapter) spinnerBloodGroup.getAdapter();

                    int position = adapter.getPosition(bloodGroup);

                    if (position >= 0) {
                        spinnerBloodGroup.setSelection(position);
                    }
                }
            }
        } finally {
            cursor.close();
        }
    }

    // Date Picker
    private void showDatePicker() {

        Calendar calendar = Calendar.getInstance();

        DatePickerDialog datePickerDialog = new DatePickerDialog(
                requireContext(),
                (datePicker, year, month, day) -> {

                    Calendar selectedDate = Calendar.getInstance();
                    selectedDate.set(year, month, day);

                    SimpleDateFormat dateFormat =
                            new SimpleDateFormat(
                                    "dd/MM/yyyy",
                                    Locale.getDefault()
                            );

                    etDateOfBirth.setText(
                            dateFormat.format(selectedDate.getTime())
                    );
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );

        datePickerDialog.getDatePicker()
                .setMaxDate(System.currentTimeMillis());

        datePickerDialog.show();
    }

    // Blood Group Spinner
    private void setupBloodGroupSpinner() {

        String[] bloodGroups = {
                "Select blood group",
                "A+", "A-", "B+", "B-",
                "AB+", "AB-", "O+", "O-"
        };

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                bloodGroups
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerBloodGroup.setAdapter(adapter);
    }

    // Save or update Basic Information
    private void saveBasicInformation() {

        String dateOfBirth =
                etDateOfBirth.getText().toString().trim();

        String heightText =
                etHeight.getText().toString().trim();

        String weightText =
                etWeight.getText().toString().trim();

        if (dateOfBirth.isEmpty()) {
            etDateOfBirth.setError("Please select your date of birth");
            etDateOfBirth.requestFocus();
            return;
        }

        if (heightText.isEmpty()) {
            etHeight.setError("Please enter your height");
            etHeight.requestFocus();
            return;
        }

        if (weightText.isEmpty()) {
            etWeight.setError("Please enter your weight");
            etWeight.requestFocus();
            return;
        }

        if (spinnerBloodGroup.getSelectedItemPosition() == 0) {
            Toast.makeText(
                    requireContext(),
                    "Please select your blood group",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        double height;
        double weight;

        try {
            height = Double.parseDouble(heightText.replace(",", "."));
            weight = Double.parseDouble(weightText.replace(",", "."));

        } catch (NumberFormatException e) {
            Toast.makeText(
                    requireContext(),
                    "Please enter valid numbers",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        if (height <= 0 || weight <= 0) {
            Toast.makeText(
                    requireContext(),
                    "Height and weight must be positive numbers",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        String bloodGroup =
                spinnerBloodGroup.getSelectedItem().toString();

        long userId =
                ((MedicalProfileActivity) requireActivity()).getUserId();

        if (userId == -1) {
            Toast.makeText(
                    requireContext(),
                    "User not identified. Please log in again.",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        boolean saved = databaseHelper.saveBasicInformation(
                userId,
                dateOfBirth,
                height,
                weight,
                bloodGroup
        );

        if (saved) {

            Toast.makeText(
                    requireContext(),
                    editMode
                            ? "Basic information updated!"
                            : "Basic information saved successfully!",
                    Toast.LENGTH_SHORT
            ).show();

            // Update progress: 1 section completed
            ((MedicalProfileActivity) requireActivity())
                    .updateProgress(1);

            // Move to Medical History
            requireActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(
                            R.id.fragmentContainer,
                            new MedicalHistoryFragment()
                    )
                    .commit();

        } else {

            Toast.makeText(
                    requireContext(),
                    "Error saving information",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }
}
