
package com.example.careplus;

import android.os.Bundle;
import android.content.Intent;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class SignUpActivity extends AppCompatActivity {

    EditText etFirstName, etLastName, etEmail;
    EditText etPassword, etConfirmPassword;

    Button btnCreateAccount;
    TextView tvLogin;

    DatabaseHelper databaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sign_up);

        // Initialize database
        databaseHelper = new DatabaseHelper(this);

        // Connect XML elements to Java
        etFirstName = findViewById(R.id.etFirstName);
        etLastName = findViewById(R.id.etLastName);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);

        btnCreateAccount = findViewById(R.id.btnCreateAccount);
        tvLogin = findViewById(R.id.tvLogin);

        // Create Account button
        btnCreateAccount.setOnClickListener(v -> registerUser());

        // Navigate to Login
        tvLogin.setOnClickListener(v -> {
            Intent intent = new Intent(
                    SignUpActivity.this,
                    LoginActivity.class
            );
            startActivity(intent);
        });
    }

    private void registerUser() {

        String firstName = etFirstName.getText().toString().trim();
        String lastName = etLastName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();
        String confirmPassword = etConfirmPassword.getText().toString();

        // Check empty fields
        if (firstName.isEmpty() || lastName.isEmpty()
                || email.isEmpty() || password.isEmpty()
                || confirmPassword.isEmpty()) {

            Toast.makeText(this,
                    "Please fill in all fields",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        // Check email format
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Invalid email address");
            etEmail.requestFocus();
            return;
        }

        // Check password length
        if (password.length() < 8) {
            etPassword.setError("Password must contain at least 8 characters");
            etPassword.requestFocus();
            return;
        }

        // Check password confirmation
        if (!password.equals(confirmPassword)) {
            etConfirmPassword.setError("Passwords do not match");
            etConfirmPassword.requestFocus();
            return;
        }

        // Register user in database
        int result = databaseHelper.registerUser(
                firstName,
                lastName,
                email,
                password
        );

        if (result == DatabaseHelper.REGISTER_SUCCESS) {

            Toast.makeText(this,
                    "Account created successfully!",
                    Toast.LENGTH_LONG).show();

            // Open Login screen
            Intent intent = new Intent(
                    SignUpActivity.this,
                    LoginActivity.class
            );

            startActivity(intent);
            finish();

        } else if (result == DatabaseHelper.REGISTER_EMAIL_EXISTS) {

            etEmail.setError("This email is already registered");
            etEmail.requestFocus();

        } else {

            Toast.makeText(this,
                    "Registration failed. Please try again.",
                    Toast.LENGTH_SHORT).show();
        }
    }
}
