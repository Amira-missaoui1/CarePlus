
package com.example.careplus;

import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class MyMedicationsActivity extends AppCompatActivity {

    private long userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_my_medications);

        // Receive connected user's ID
        userId = getIntent().getLongExtra("USER_ID", -1);

        if (userId <= 0) {

            Toast.makeText(
                    this,
                    "User information not found. Please log in again.",
                    Toast.LENGTH_LONG
            ).show();

            finish();
            return;
        }

        // Back button
        Button btnBack = findViewById(R.id.btnBackMedications);

        btnBack.setOnClickListener(v -> finish());

        // Load medications fragment
        if (savedInstanceState == null) {

            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(
                            R.id.medicationsFragmentContainer,
                            new MedicationsFragment()
                    )
                    .commit();
        }
    }
}
