
package com.example.careplus;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class MedicalProfileActivity extends AppCompatActivity {

    private long userId;
    private boolean editMode;

    // Progress components
    private ProgressBar profileProgress;
    private TextView tvProgress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_medical_profile);

        // Initialize progress components
        profileProgress = findViewById(R.id.profileProgress);
        tvProgress = findViewById(R.id.tvProgress);

        // Initial progress
        updateProgress(0);

        // Receive user information
        userId = getIntent().getLongExtra("USER_ID", -1);
        editMode = getIntent().getBooleanExtra("EDIT_MODE", false);

        if (userId <= 0) {
            Toast.makeText(
                    this,
                    "User information not found",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        // Load first fragment
        if (savedInstanceState == null) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(
                            R.id.fragmentContainer,
                            new BasicInformationFragment()
                    )
                    .commit();
        }

        // Handle system bars insets
        View mainView = findViewById(R.id.main);

        int initialLeft = mainView.getPaddingLeft();
        int initialTop = mainView.getPaddingTop();
        int initialRight = mainView.getPaddingRight();
        int initialBottom = mainView.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(
                mainView,
                (v, insets) -> {

                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    v.setPadding(
                            initialLeft + systemBars.left,
                            initialTop + systemBars.top,
                            initialRight + systemBars.right,
                            initialBottom + systemBars.bottom
                    );

                    return insets;
                }
        );
    }

    // Update profile creation progress
    public void updateProgress(int completedSections) {

        // Keep progress between 0 and 3
        completedSections = Math.max(
                0,
                Math.min(3, completedSections)
        );

        profileProgress.setMax(3);
        profileProgress.setProgress(completedSections);

        tvProgress.setText(
                completedSections + " of 3 sections completed"
        );
    }

    public long getUserId() {
        return userId;
    }

    public boolean isEditMode() {
        return editMode;
    }
}
