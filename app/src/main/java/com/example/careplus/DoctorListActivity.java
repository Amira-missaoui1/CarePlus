
package com.example.careplus;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Map;

public class DoctorListActivity extends AppCompatActivity {

    private DatabaseHelper databaseHelper;
    private RecyclerView recyclerDoctors;//Représente le RecyclerView défini
    // dans le fichier XML activity_doctor_list.xml.
    //Il servira à afficher les médecins.
    private TextView tvSelectedSpecialty;//Représente le TextView qui affiche la spécialité sélectionnée.

    private FusedLocationProviderClient fusedLocationClient;//FusedLocationProviderClient est une classe de Google Play Services
    // qui permet de demander la position géographique du téléphone.

    private String selectedSpecialty;//stocke la spécialité choisie par l'utilisateur.
    private long userId;

    // User's current position
    private double userLatitude;
    private double userLongitude;

    private boolean locationAvailable = false;//Cette variable indique si la position
    // de l'utilisateur a été récupérée correctement

    // Permission launcher Cette déclaration permet de demander à l’utilisateur les permissions de localisation
    // (précise et approximative), puis de récupérer automatiquement sa réponse.
    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestMultiplePermissions(),
                    this::onLocationPermissionResult
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_doctor_list);

        // Initialize DatabaseHelper
        databaseHelper = new DatabaseHelper(this);

        // Insert demo doctors if the table is empty
        databaseHelper.insertSampleDoctorsIfEmpty();

        // Insert demo availability slots if the table is empty
        databaseHelper.insertSampleAvailabilityIfEmpty();

        // Initialisation du service de localisation
        fusedLocationClient =
                LocationServices.getFusedLocationProviderClient(this);

        // Ces instructions font le lien entre le code Java et les composants définis dans le fichier XML.
        recyclerDoctors = findViewById(R.id.recyclerDoctors);
        tvSelectedSpecialty = findViewById(R.id.tvSelectedSpecialty);

        // définit la manière dont les médecins seront affichés.
        recyclerDoctors.setLayoutManager(
                new LinearLayoutManager(this)
        );

        // Récupération des informations envoyées par l'activité précédente
        selectedSpecialty =
                getIntent().getStringExtra("SPECIALTY");

        userId = getIntent().getLongExtra("USER_ID", -1);

        // Check user information
        if (userId <= 0) {
            Toast.makeText(
                    this,
                    "User information is missing. Please log in again.",
                    Toast.LENGTH_LONG
            ).show();

            finish();
            return;
        }

        // Check selected specialty
        if (selectedSpecialty == null || selectedSpecialty.isEmpty()) {

            Toast.makeText(
                    this,
                    "No specialty selected",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        // Display selected specialty
        tvSelectedSpecialty.setText(
                "Doctors specialized in " + selectedSpecialty
        );

        // Request location permission
        //vérifier si l'utilisateur a autorisé l'application à accéder à sa localisation
        checkLocationPermission();

        // Handle system bars
        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main), (v, insets) -> {

                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    v.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom
                    );

                    return insets;
                }
        );
    }

    // Check location permission
    private void checkLocationPermission() {//vérifier si l'utilisateur a autorisé
        // l'application CarePlus à accéder à sa localisation.

        boolean fineLocationGranted =
                ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

        boolean coarseLocationGranted =
                ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

        if (fineLocationGranted || coarseLocationGranted) {

            getUserLocation();

        } else {

            locationPermissionLauncher.launch(
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    }
            );
        }
    }

    // Handle permission result
    private void onLocationPermissionResult(//vérifier la réponse de l'utilisateur et de décider si l'application
                                            // peut récupérer sa position ou doit afficher les médecins sans distance.
            Map<String, Boolean> permissions) {

        boolean fineGranted = Boolean.TRUE.equals(
                permissions.get(Manifest.permission.ACCESS_FINE_LOCATION)
        );

        boolean coarseGranted = Boolean.TRUE.equals(
                permissions.get(Manifest.permission.ACCESS_COARSE_LOCATION)
        );

        if (fineGranted || coarseGranted) {

            getUserLocation();

        } else {

            Toast.makeText(
                    this,
                    "Location permission denied. Showing doctors without distance.",
                    Toast.LENGTH_LONG
            ).show();

            loadDoctors(selectedSpecialty);
        }
    }

    // Get user's current location
    private void getUserLocation() {//récupérer la position géographique actuelle de l'utilisateur (latitude et longitude) grâce au service de localisation de Google

        boolean fineGranted =
                ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

        boolean coarseGranted =
                ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

        if (!fineGranted && !coarseGranted) {
            loadDoctors(selectedSpecialty);
            return;
        }

        CancellationTokenSource cancellationTokenSource =
                new CancellationTokenSource();

        fusedLocationClient.getCurrentLocation(
                Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                cancellationTokenSource.getToken()
        ).addOnSuccessListener(location -> {

            if (location != null) {

                userLatitude = location.getLatitude();
                userLongitude = location.getLongitude();

                locationAvailable = true;

                Toast.makeText(
                        this,
                        "Your location has been retrieved successfully",
                        Toast.LENGTH_SHORT
                ).show();

            } else {

                locationAvailable = false;

                Toast.makeText(
                        this,
                        "Unable to retrieve your location",
                        Toast.LENGTH_SHORT
                ).show();
            }

            // Display doctors
            loadDoctors(selectedSpecialty);

        }).addOnFailureListener(exception -> {

            locationAvailable = false;

            Toast.makeText(
                    this,
                    "Location error: " + exception.getMessage(),
                    Toast.LENGTH_LONG
            ).show();

            loadDoctors(selectedSpecialty);
        });
    }

    // Load doctors from SQLite
    //récupérer les médecins correspondant à la spécialité sélectionnée, calculer leur
    // distance par rapport à l'utilisateur si sa localisation est disponible,
    // trier les médecins du plus proche au plus éloigné et les afficher dans le RecyclerView.
    private void loadDoctors(String specialty) {

        // Retrieve doctors from SQLite
        ArrayList<Doctor> doctors =
                databaseHelper.getDoctorsBySpecialty(specialty);

        if (doctors.isEmpty()) {

            Toast.makeText(
                    this,
                    "No doctors found for this specialty",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        // Calculate distance for each doctor
        if (locationAvailable) {

            for (Doctor doctor : doctors) {

                float[] results = new float[1];

                Location.distanceBetween(
                        userLatitude,
                        userLongitude,
                        doctor.getLatitude(),
                        doctor.getLongitude(),
                        results
                );

                // Store distance in kilometers
                double distanceKm = results[0] / 1000.0;

                doctor.setDistance(distanceKm);
            }

            // Sort doctors from nearest to farthest
            Collections.sort(doctors, new Comparator<Doctor>() {
                @Override
                public int compare(Doctor doctor1, Doctor doctor2) {
                    return Double.compare(
                            doctor1.getDistance(),
                            doctor2.getDistance()
                    );
                }
            });
        }

        // Display doctors and pass user ID to adapter
        DoctorAdapter adapter = new DoctorAdapter(doctors, userId);
        recyclerDoctors.setAdapter(adapter);
    }
}
