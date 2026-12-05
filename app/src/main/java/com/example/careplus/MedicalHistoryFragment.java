
package com.example.careplus;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.util.ArrayList;
import java.util.List;

public class MedicalHistoryFragment extends Fragment {

    private CheckBox cbNoAllergies, cbOtherAllergies;
    private CheckBox cbNoConditions, cbOtherConditions;

    private EditText etOtherAllergies;
    private EditText etOtherConditions;
    private EditText etPreviousSurgeries;

    private RadioGroup rgSurgeries;

    private DatabaseHelper databaseHelper;

    public MedicalHistoryFragment() {
        // Required empty public constructor
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_medical_history,
                container,
                false
        );

        databaseHelper = new DatabaseHelper(requireContext());

        // Allergies
        cbNoAllergies = view.findViewById(R.id.cbNoAllergies);
        cbOtherAllergies = view.findViewById(R.id.cbOtherAllergies);
        etOtherAllergies = view.findViewById(R.id.etOtherAllergies);

        // Chronic conditions
        cbNoConditions = view.findViewById(R.id.cbNoConditions);
        cbOtherConditions = view.findViewById(R.id.cbOtherConditions);
        etOtherConditions = view.findViewById(R.id.etOtherConditions);

        // Previous surgeries
        rgSurgeries = view.findViewById(R.id.rgSurgeries);
        etPreviousSurgeries = view.findViewById(R.id.etPreviousSurgeries);

        Button btnPrevious =
                view.findViewById(R.id.btnPreviousHistory);

        Button btnNext =
                view.findViewById(R.id.btnNextHistory);

        setupInteractions(view);

        // Previous: return to Basic Information
        btnPrevious.setOnClickListener(v -> {

            requireActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(
                            R.id.fragmentContainer,
                            new BasicInformationFragment()
                    )
                    .commit();
        });

        // Next: save medical history
        btnNext.setOnClickListener(v -> saveMedicalHistory());

        return view;
    }

    private void setupInteractions(View view) {

        cbOtherAllergies.setOnCheckedChangeListener(
                (buttonView, isChecked) ->
                        etOtherAllergies.setVisibility(
                                isChecked ? View.VISIBLE : View.GONE
                        )
        );

        cbOtherConditions.setOnCheckedChangeListener(
                (buttonView, isChecked) ->
                        etOtherConditions.setVisibility(
                                isChecked ? View.VISIBLE : View.GONE
                        )
        );

        cbNoAllergies.setOnCheckedChangeListener(
                (buttonView, isChecked) -> {
                    if (isChecked) {
                        uncheckOtherAllergies(view);
                    }
                }
        );

        cbNoConditions.setOnCheckedChangeListener(
                (buttonView, isChecked) -> {
                    if (isChecked) {
                        uncheckOtherConditions(view);
                    }
                }
        );

        rgSurgeries.setOnCheckedChangeListener((group, checkedId) -> {

            if (checkedId == R.id.rbYesSurgeries) {
                etPreviousSurgeries.setVisibility(View.VISIBLE);
            } else {
                etPreviousSurgeries.setVisibility(View.GONE);
                etPreviousSurgeries.setText("");
            }
        });
    }

    private void uncheckOtherAllergies(View view) {

        int[] ids = {
                R.id.cbFoodAllergies,
                R.id.cbMedicationAllergies,
                R.id.cbEnvironmentalAllergies,
                R.id.cbOtherAllergies
        };

        for (int id : ids) {
            CheckBox checkBox = view.findViewById(id);
            checkBox.setChecked(false);
        }
    }

    private void uncheckOtherConditions(View view) {

        int[] ids = {
                R.id.cbDiabetes,
                R.id.cbAsthma,
                R.id.cbHypertension,
                R.id.cbHeartCondition,
                R.id.cbOtherConditions
        };

        for (int id : ids) {
            CheckBox checkBox = view.findViewById(id);
            checkBox.setChecked(false);
        }
    }

    private String getSelectedAllergies() {

        List<String> selected = new ArrayList<>();

        if (cbNoAllergies.isChecked()) {
            return "No known allergies";
        }

        if (((CheckBox) getView().findViewById(
                R.id.cbFoodAllergies)).isChecked()) {
            selected.add("Food allergies");
        }

        if (((CheckBox) getView().findViewById(
                R.id.cbMedicationAllergies)).isChecked()) {
            selected.add("Medication allergies");
        }

        if (((CheckBox) getView().findViewById(
                R.id.cbEnvironmentalAllergies)).isChecked()) {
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

    private String getSelectedConditions() {

        List<String> selected = new ArrayList<>();

        if (cbNoConditions.isChecked()) {
            return "None";
        }

        if (((CheckBox) getView().findViewById(
                R.id.cbDiabetes)).isChecked()) {
            selected.add("Diabetes");
        }

        if (((CheckBox) getView().findViewById(
                R.id.cbAsthma)).isChecked()) {
            selected.add("Asthma");
        }

        if (((CheckBox) getView().findViewById(
                R.id.cbHypertension)).isChecked()) {
            selected.add("Hypertension");
        }

        if (((CheckBox) getView().findViewById(
                R.id.cbHeartCondition)).isChecked()) {
            selected.add("Heart condition");
        }

        if (cbOtherConditions.isChecked()) {

            String other = etOtherConditions.getText().toString().trim();

            if (!other.isEmpty()) {
                selected.add("Other: " + other);
            }
        }

        return String.join(", ", selected);
    }

    private void saveMedicalHistory() {

        String allergies = getSelectedAllergies();
        String conditions = getSelectedConditions();

        // Validate Other allergy
        if (cbOtherAllergies.isChecked()
                && etOtherAllergies.getText().toString().trim().isEmpty()) {

            etOtherAllergies.setError("Please specify your allergies");
            etOtherAllergies.requestFocus();
            return;
        }

        // Validate Other condition
        if (cbOtherConditions.isChecked()
                && etOtherConditions.getText().toString().trim().isEmpty()) {

            etOtherConditions.setError("Please specify your condition");
            etOtherConditions.requestFocus();
            return;
        }

        String surgeries = "";

        if (rgSurgeries.getCheckedRadioButtonId() == R.id.rbNoSurgeries) {

            surgeries = "No";

        } else if (rgSurgeries.getCheckedRadioButtonId() == R.id.rbYesSurgeries) {

            surgeries = etPreviousSurgeries.getText().toString().trim();

            if (surgeries.isEmpty()) {
                etPreviousSurgeries.setError("Please describe the surgeries");
                etPreviousSurgeries.requestFocus();
                return;
            }

        } else {

            Toast.makeText(
                    requireContext(),
                    "Please select an answer for previous surgeries",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        long userId =
                ((MedicalProfileActivity) requireActivity()).getUserId();

        boolean saved = databaseHelper.saveMedicalHistory(
                userId,
                allergies,
                conditions,
                surgeries
        );

        if (saved) {

            Toast.makeText(
                    requireContext(),
                    "Medical history saved successfully!",
                    Toast.LENGTH_SHORT
            ).show();

            // Update progress: 2 of 3 sections completed
            ((MedicalProfileActivity) requireActivity())
                    .updateProgress(2);

            // Navigate directly to Emergency Contact
            requireActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(
                            R.id.fragmentContainer,
                            new EmergencyContactFragment()
                    )
                    .commit();

        } else {

            Toast.makeText(
                    requireContext(),
                    "Unable to save medical history. Please complete Basic Information first.",
                    Toast.LENGTH_LONG
            ).show();
        }
    }
}
