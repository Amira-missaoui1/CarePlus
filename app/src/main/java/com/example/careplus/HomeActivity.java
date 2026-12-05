
package com.example.careplus;

import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class HomeActivity extends AppCompatActivity {

    private DatabaseHelper databaseHelper;
    private long userId;

    private TextView tvWelcome;
    private TextView tvNextAppointmentDoctor;
    private TextView tvNextAppointmentDetails;
    private TextView tvTodayMedications;
    private TextView tvNextReminder;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_home);

        // Receive connected user's information
        String firstName = getIntent().getStringExtra("USER_FIRST_NAME");
        userId = getIntent().getLongExtra("USER_ID", -1);

        // Initialize database
        databaseHelper = new DatabaseHelper(this);

        // Insert sample doctors if necessary
        databaseHelper.insertSampleDoctorsIfEmpty();

        // Initialize Dashboard views
        initializeDashboardViews();

        // Welcome message
        if (firstName != null && !firstName.isEmpty()) {
            tvWelcome.setText("Welcome, " + firstName + "!");
        }

        // Configure navigation
        setupNavigation();

        // System bars pour éviter que le contenu du Dashboard soit caché par la barre de statut ou la barre de navigation Android
        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main),
                (v, insets) -> {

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

    // =================================================
    // INITIALIZE DASHBOARD VIEWS
    // =================================================

    private void initializeDashboardViews() {

        tvWelcome = findViewById(R.id.tvWelcome);

        tvNextAppointmentDoctor =
                findViewById(R.id.tvNextAppointmentDoctor);

        tvNextAppointmentDetails =
                findViewById(R.id.tvNextAppointmentDetails);

        tvTodayMedications =
                findViewById(R.id.tvTodayMedications);

        tvNextReminder =
                findViewById(R.id.tvNextReminder);
    }

    // =================================================
    // NAVIGATION
    // =================================================

    private void setupNavigation() {

        // Appointments
        LinearLayout cardAppointments =
                findViewById(R.id.cardAppointments);

        cardAppointments.setOnClickListener(v -> {

            Intent intent = new Intent(
                    HomeActivity.this,
                    AppointmentsActivity.class
            );

            intent.putExtra("USER_ID", userId);
            startActivity(intent);
        });

        // My Profile
        LinearLayout cardMyProfile =
                findViewById(R.id.cardMyProfile);

        cardMyProfile.setOnClickListener(v -> {

            if (userId <= 0) {
                showMissingUserMessage();
                return;
            }

            Cursor cursor = databaseHelper.getMedicalProfile(userId);

            boolean profileExists = false;

            if (cursor != null) {
                profileExists = cursor.moveToFirst();
                cursor.close();
            }

            Intent intent;

            if (profileExists) {
                intent = new Intent(
                        HomeActivity.this,
                        ViewMedicalProfileActivity.class
                );
            } else {
                intent = new Intent(
                        HomeActivity.this,
                        MedicalProfileActivity.class
                );
            }

            intent.putExtra("USER_ID", userId);
            startActivity(intent);
        });

        // My Medications
        LinearLayout cardMyMedications =
                findViewById(R.id.cardMyMedications);

        cardMyMedications.setOnClickListener(v -> {

            if (userId <= 0) {
                showMissingUserMessage();
                return;
            }

            Intent intent = new Intent(
                    HomeActivity.this,
                    MyMedicationsActivity.class
            );

            intent.putExtra("USER_ID", userId);
            startActivity(intent);
        });
        // Health
        LinearLayout cardHealth = findViewById(R.id.cardHealth);

        cardHealth.setOnClickListener(v -> {

            Intent intent = new Intent(
                    HomeActivity.this,
                    HealthActivity.class
            );

            startActivity(intent);
        });
    }

    private void showMissingUserMessage() {
        Toast.makeText(
                this,
                "User information is missing. Please log in again.",
                Toast.LENGTH_SHORT
        ).show();
    }

    // =================================================
    // REFRESH DASHBOARD
    // =================================================

    @Override
    protected void onResume() {
        super.onResume();

        if (databaseHelper != null && userId > 0) {
            loadNextAppointment();
            loadTodayMedications();
            loadNextReminder();
        }
    }

    // =================================================
    // 1. NEXT APPOINTMENT
    // =================================================

    private void loadNextAppointment() {

        SQLiteDatabase db = databaseHelper.getReadableDatabase();

//Pour obtenir la date actuel sous forme de text
        String currentDate = new SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.US
        ).format(new Date());
//pour récupérer l'heure actuel
        String currentTime = new SimpleDateFormat(
                "HH:mm",
                Locale.US
        ).format(new Date());

        String query =
                "SELECT d.first_name, d.last_name, d.specialty, " +
                        "a.appointment_date, a.appointment_time " +
                        "FROM appointments a " +
                        "INNER JOIN doctors d ON a.doctor_id = d.id " +
                        "WHERE a.user_id = ? " +
                        "AND a.status = 'Scheduled' " +
                        "AND (a.appointment_date > ? " +
                        "OR (a.appointment_date = ? AND a.appointment_time >= ?)) " +
                        "ORDER BY a.appointment_date ASC, " +//trier les rendez vous
                        "a.appointment_time ASC LIMIT 1";

        try (Cursor cursor = db.rawQuery(//exécute la requete sql et retourne un cursor contenant le résultat
                query,
                new String[]{
                        String.valueOf(userId),
                        currentDate,
                        currentDate,
                        currentTime
                }
        )) {

            if (cursor.moveToFirst()) {//on positionne le curseur sur le premier résultat

                String firstName = cursor.getString(0);
                String lastName = cursor.getString(1);
                String specialty = cursor.getString(2);
                String date = cursor.getString(3);
                String time = cursor.getString(4);

                tvNextAppointmentDoctor.setText(
                        "Dr. " + firstName + " " + lastName //Nous affichons le nom du médecin dans le TextView correspondant.
                );

                String formattedDate = formatAppointmentDate(date);

                tvNextAppointmentDetails.setText(
                        formattedDate + "  ·  " + time +
                                "\n" + specialty
                );

            } else { //si aucun rendez vous n'existe

                tvNextAppointmentDoctor.setText(
                        "No upcoming appointment"
                );

                tvNextAppointmentDetails.setText(
                        "Book an appointment with a doctor."
                );
            }
        }
    }

    // Format appointment date
    private String formatAppointmentDate(String date) {//transformer la date du rendez-vous en
        // un format plus lisible pour l'utilisateur avant de l'afficher dans le Dashboard

        try {

            SimpleDateFormat inputFormat =
                    new SimpleDateFormat("yyyy-MM-dd", Locale.US);

            SimpleDateFormat outputFormat =
                    new SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault());

            Date parsedDate = inputFormat.parse(date);

            if (parsedDate != null) {
                return outputFormat.format(parsedDate);
            }

        } catch (ParseException e) {
            e.printStackTrace();
        }

        return date;
    }

    // =================================================
    // 2. TODAY'S MEDICATIONS
    // =================================================

    private void loadTodayMedications() {

        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        String query =
                "SELECT medication_name " +
                        "FROM medications " +
                        "WHERE user_id = ? " +
                        "ORDER BY medication_name ASC";

        try (Cursor cursor = db.rawQuery(//rawQuery()exécute une requête SQL de lecture.
                query,
                new String[]{String.valueOf(userId)}
        )) {

            int count = cursor.getCount();//retourne nb de ligne total trouvé par la requete

            if (count == 0) {

                tvTodayMedications.setText(
                        "No medications added"
                );

                return;
            }

            StringBuilder medicationNames = new StringBuilder();

            int displayedCount = 0;//compte le nombre de médicaments déja affiché

            while (cursor.moveToNext() && displayedCount < 2) { //Pour afficher au max deux médicaments dans le dashboard

                if (displayedCount > 0) {
                    medicationNames.append("\n");
                }

                medicationNames.append("• ")
                        .append(cursor.getString(0));//cursor.getString(0) récupère la première colonne
                          // sélectionnée par SQL, donc medication_name


                displayedCount++; //on augmente le compteur aprés chaque médicament affiché
            }

            if (count > 2) {//Si l'utilisateur possède plus de deux médicaments,
                // on affiche les deux premiers et le nombre de médicaments restants.
                medicationNames.append("\n+ ")
                        .append(count - 2)
                        .append(" more");
            }

            tvTodayMedications.setText(medicationNames.toString());//Afficher le rslt dans dashboard
        }
    }

    // =================================================
    // 3. NEXT MEDICATION REMINDER
    // =================================================

    private void loadNextReminder() {

        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        String currentTime = new SimpleDateFormat(
                "HH:mm",
                Locale.US
        ).format(new Date());//Récupérer l'heure actuelle

        String query =//rechercher le premier rappel aujourd'hui
                "SELECT m.medication_name, r.reminder_time " +
                        "FROM medication_reminder_times r " +
                        "INNER JOIN medications m " +
                        "ON r.medication_id = m.id " +//Cela permet de retrouver le nom du médicament correspondant à chaque rappel
                        "WHERE m.user_id = ? " +//récupérer uniquement les médicaments de l'utilisateur connecté.
                        "AND r.reminder_time >= ? " +//récupérer les rappels dont l'heure est supérieure ou égale à l'heure actuelle.
                        "ORDER BY r.reminder_time ASC LIMIT 1";//Trier et sélectionner le prochain rappel

        try (Cursor cursor = db.rawQuery(
                query,
                new String[]{
                        String.valueOf(userId),
                        currentTime
                }//Pour exécuter la requete
        )) {

            if (cursor.moveToFirst()) {//si un rappel est trouvé on récupére medication name et reminder time

                String medicationName = cursor.getString(0);
                String reminderTime = cursor.getString(1);

                tvNextReminder.setText(
                        medicationName + "\nToday · " + reminderTime
                );

                return;
            }
        }

        // No remaining reminder today:
        // Find the first reminder scheduled for tomorrow.

        String tomorrowQuery =
                "SELECT m.medication_name, r.reminder_time " +
                        "FROM medication_reminder_times r " +
                        "INNER JOIN medications m " +
                        "ON r.medication_id = m.id " +
                        "WHERE m.user_id = ? " +
                        "ORDER BY r.reminder_time ASC LIMIT 1";//On recherche simplement le rappel ayant
        // l'heure la plus tôt parmi les rappels de cet utilisateur.

        try (Cursor cursor = db.rawQuery(
                tomorrowQuery,
                new String[]{String.valueOf(userId)}
        )) {

            if (cursor.moveToFirst()) {

                String medicationName = cursor.getString(0);
                String reminderTime = cursor.getString(1);

                tvNextReminder.setText(
                        medicationName + "\nTomorrow · " + reminderTime
                );

            } else {

                tvNextReminder.setText(
                        "No upcoming reminder"
                );
            }
        }
    }
}
