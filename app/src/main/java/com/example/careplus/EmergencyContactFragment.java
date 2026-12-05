
package com.example.careplus;

import android.content.Intent;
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

public class EmergencyContactFragment extends Fragment {

    private EditText etEmergencyName, etEmergencyPhone;
    private Spinner spinnerRelationship;
    private DatabaseHelper databaseHelper;

    public EmergencyContactFragment() {
        // Required empty public constructor
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_emergency_contact,
                container,
                false
        );

        etEmergencyName = view.findViewById(R.id.etEmergencyName);
        etEmergencyPhone = view.findViewById(R.id.etEmergencyPhone);
        spinnerRelationship = view.findViewById(R.id.spinnerRelationship);

        Button btnPrevious =
                view.findViewById(R.id.btnPreviousEmergency);

        Button btnSave =
                view.findViewById(R.id.btnSaveEmergency);

        databaseHelper = new DatabaseHelper(requireContext());

        setupRelationshipSpinner();

        // Previous: return directly to Medical History
        btnPrevious.setOnClickListener(v -> {

            requireActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(
                            R.id.fragmentContainer,
                            new MedicalHistoryFragment()
                    )
                    .commit();
        });

        btnSave.setOnClickListener(v -> saveEmergencyContact());

        return view;
    }

    private void setupRelationshipSpinner() {

        String[] relationships = {
                "Select relationship",
                "Parent",
                "Brother",
                "Sister",
                "Spouse",
                "Friend",
                "Other"
        };

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                relationships
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerRelationship.setAdapter(adapter);
    }

    private void saveEmergencyContact() {

        String name = etEmergencyName.getText().toString().trim();
        String phone = etEmergencyPhone.getText().toString().trim();

        if (name.isEmpty()) {
            etEmergencyName.setError("Please enter the contact's name");
            etEmergencyName.requestFocus();
            return;
        }

        if (phone.isEmpty()) {
            etEmergencyPhone.setError("Please enter the phone number");
            etEmergencyPhone.requestFocus();
            return;
        }

        if (spinnerRelationship.getSelectedItemPosition() == 0) {
            Toast.makeText(
                    requireContext(),
                    "Please select a relationship",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        String relationship =
                spinnerRelationship.getSelectedItem().toString();

        long userId =
                ((MedicalProfileActivity) requireActivity()).getUserId();

        if (userId <= 0) {
            Toast.makeText(
                    requireContext(),
                    "User not found. Please log in again.",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        boolean saved = databaseHelper.saveEmergencyContact(
                userId,
                name,
                phone,
                relationship
        );

        if (saved) {

            // All 3 profile sections are completed
            ((MedicalProfileActivity) requireActivity())
                    .updateProgress(3);

            String firstName =
                    databaseHelper.getUserFirstNameById(userId);

            Toast.makeText(
                    requireContext(),
                    "Medical profile saved successfully!",
                    Toast.LENGTH_LONG
            ).show();

            // Redirect to HomeActivity
            Intent intent = new Intent(
                    requireActivity(),
                    HomeActivity.class
            );

            intent.putExtra("USER_ID", userId);
            intent.putExtra("USER_FIRST_NAME", firstName);

            startActivity(intent);

            // Close MedicalProfileActivity
            requireActivity().finish();

        } else {

            Toast.makeText(
                    requireContext(),
                    "Unable to save emergency contact.",
                    Toast.LENGTH_LONG
            ).show();
        }
    }
}
