
package com.example.careplus;

import android.os.Bundle;
import android.content.Intent;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class LoginActivity extends AppCompatActivity {

    EditText etEmail, etPassword;
    Button btnLogin;
    TextView tvSignUp;

    DatabaseHelper databaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // Initialize database
        databaseHelper = new DatabaseHelper(this);

        // Connect XML elements to Java
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);

        btnLogin = findViewById(R.id.btnLogin);
        tvSignUp = findViewById(R.id.tvSignUp);

        // Login button
        btnLogin.setOnClickListener(v -> loginUser());

        // Navigate to Sign Up
        tvSignUp.setOnClickListener(v -> {
            Intent intent = new Intent(
                    LoginActivity.this,
                    SignUpActivity.class
            );
            startActivity(intent);
        });
    }

    private void loginUser() {

        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();

        // Check empty fields
        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this,
                    "Please enter your email and password",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        // Check email format
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Invalid email address");
            etEmail.requestFocus();
            return;
        }

        // Check user credentials
        boolean isValid = databaseHelper.checkUser(email, password);

        if (isValid) {

            Toast.makeText(this,
                    "Login successful!",
                    Toast.LENGTH_SHORT).show();

            // Get the user's information from the database
            String firstName = databaseHelper.getUserFirstName(email);
            long userId = databaseHelper.getUserIdByEmail(email);

            // Verify that the user ID was found
            if (userId == -1) {
                Toast.makeText(this,
                        "Unable to retrieve user information",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            // Open HomeActivity
            Intent intent = new Intent(
                    LoginActivity.this,
                    HomeActivity.class
            );

            // Send the first name and user ID
            intent.putExtra("USER_FIRST_NAME", firstName);
            intent.putExtra("USER_ID", userId);

            startActivity(intent);
            finish();

        } else {

            Toast.makeText(this,
                    "Incorrect email or password",
                    Toast.LENGTH_SHORT).show();
        }
    }
}
