
package com.example.careplus;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class AppointmentsActivity extends AppCompatActivity {

    private DatabaseHelper databaseHelper;

    private long userId;

    private LinearLayout layoutUpcomingAppointments;
    private LinearLayout layoutPastAppointments;

    private TextView tvNoUpcomingAppointments;
    private TextView tvNoPastAppointments;

    private Button btnBookAppointment;

// les couleurs qu'on a utulisé dans appointments activity
    private final int BLUE = Color.rgb(36, 123, 160);
    private final int DARK_TEXT = Color.rgb(36, 55, 70);
    private final int GRAY_TEXT = Color.rgb(113, 130, 150);
    private final int WHITE = Color.WHITE;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_appointments);//Elle charge le fichier XML correspondant à notre écran.

        databaseHelper = new DatabaseHelper(this);//Cette instruction crée un objet DatabaseHelper.

        // Receive user ID
        userId = getIntent().getLongExtra("USER_ID", -1);

        // Initialize views
        layoutUpcomingAppointments =//récupérer un composant défini dans le XML et de le manipuler depuis Java.
                findViewById(R.id.layoutUpcomingAppointments);

        layoutPastAppointments =
                findViewById(R.id.layoutPastAppointments);

        tvNoUpcomingAppointments =
                findViewById(R.id.tvNoUpcomingAppointments);

        tvNoPastAppointments =
                findViewById(R.id.tvNoPastAppointments);

        btnBookAppointment =
                findViewById(R.id.btnBookAppointment);

        // Open booking screen
        btnBookAppointment.setOnClickListener(v -> {

            Intent intent = new Intent(
                    AppointmentsActivity.this,
                    BookAppointmentActivity.class
            );

            intent.putExtra("USER_ID", userId);

            startActivity(intent);
        });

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

    // Refresh appointments when returning to this screen
    @Override
    protected void onResume() {
        super.onResume();

        if (databaseHelper != null &&
                layoutUpcomingAppointments != null &&
                userId > 0) {

            loadAppointments();
        }
    }

    // Load appointments from SQLite
    private void loadAppointments() {//Son objectif est de récupérer les rendez-vous de l'utilisateur depuis SQLite,
        // de les classer en deux catégories (Upcoming et Past), puis de les afficher dans l'interface.

        layoutUpcomingAppointments.removeAllViews();//permet donc de repartir d'un affichage vide
        // avant de reconstruire les cartes.
        layoutPastAppointments.removeAllViews();

        // Mark appointments whose scheduled time has passed
        // as completed for this local demonstration.
        databaseHelper.markPastAppointmentsCompleted(userId);//vérifier les rendez-vous de l'utilisateur dont la date et
        // l'heure sont déjà passées et de mettre leur statut à Completed.

        Cursor cursor =//Récupérer les rendez-vous depuis SQLite
                databaseHelper.getUserAppointments(userId);

        int upcomingCount = 0;//nombre de rendez-vous à venir
        int pastCount = 0;//nombre de rendez-vous passés

        try {

            if (cursor.moveToFirst()) {//Cette instruction positionne le Cursor sur la première ligne des résultats.

                do {

                    long appointmentId =
                            cursor.getLong(
                                    cursor.getColumnIndexOrThrow(
                                            "appointment_id"
                                    )
                            );

                    int doctorId =
                            cursor.getInt(
                                    cursor.getColumnIndexOrThrow(
                                            "doctor_id"
                                    )
                            );

                    String firstName =
                            cursor.getString(
                                    cursor.getColumnIndexOrThrow(
                                            "first_name"
                                    )
                            );

                    String lastName =
                            cursor.getString(
                                    cursor.getColumnIndexOrThrow(
                                            "last_name"
                                    )
                            );

                    String specialty =
                            cursor.getString(
                                    cursor.getColumnIndexOrThrow(
                                            "specialty"
                                    )
                            );

                    String date =
                            cursor.getString(
                                    cursor.getColumnIndexOrThrow(
                                            "appointment_date"
                                    )
                            );

                    String time =
                            cursor.getString(
                                    cursor.getColumnIndexOrThrow(
                                            "appointment_time"
                                    )
                            );

                    String reason =
                            cursor.getString(
                                    cursor.getColumnIndexOrThrow(
                                            "reason"
                                    )
                            );

                    String status =
                            cursor.getString(
                                    cursor.getColumnIndexOrThrow(
                                            "status"
                                    )
                            );

                    boolean hasReview =
                            cursor.getInt(
                                    cursor.getColumnIndexOrThrow(
                                            "has_review"
                                    )
                            ) == 1;

                    String doctorName =
                            "Dr. " + firstName + " " + lastName;

                    // Create appointment card : Elle reçoit les informations que nous venons
                    // de récupérer et construit une carte graphique.
                    LinearLayout card = createAppointmentCard(
                            appointmentId,
                            doctorId,
                            doctorName,
                            specialty,
                            date,
                            time,
                            reason,
                            status,
                            hasReview
                    );

                    if ("Scheduled".equals(status)) {// Classer la carte dans Upcoming ou Past

                        layoutUpcomingAppointments.addView(card);
                        upcomingCount++;

                    } else {

                        layoutPastAppointments.addView(card);
                        pastCount++;
                    }

                } while (cursor.moveToNext());
            }

        } finally {
            cursor.close();
        }

        // Display empty messages : permet de gérer l'affichage des messages
        // lorsqu'il n'y a aucun rendez-vous dans les listes Upcoming ou Past.
        tvNoUpcomingAppointments.setVisibility(
                upcomingCount == 0 ? View.VISIBLE : View.GONE
        );

        tvNoPastAppointments.setVisibility(
                pastCount == 0 ? View.VISIBLE : View.GONE
        );
    }

    // Create an appointment card
    private LinearLayout createAppointmentCard(
            long appointmentId,
            int doctorId,
            String doctorName,
            String specialty,
            String date,
            String time,
            String reason,
            String status,
            boolean hasReview) {

        LinearLayout card = new LinearLayout(this);//Créer le conteneur principal de la carte

        card.setOrientation(LinearLayout.VERTICAL);//Parce que nous voulons placer plusieurs informations
        // verticalement dans une même carte.


        card.setPadding(//définit l'espace intérieur entre le bord du conteneur et son contenu.
                dp(18),
                dp(18),
                dp(18),
                dp(18)
        );

        card.setBackground(createAppointmentBackground());

        LinearLayout.LayoutParams cardParams =//Définir les dimensions et les marges de la carte
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        cardParams.setMargins(
                0,
                dp(12),
                0,
                dp(4)
        );

        card.setLayoutParams(cardParams);

        // Doctor name : add doctor name
        TextView tvDoctor = new TextView(this);

        tvDoctor.setText(doctorName);
        tvDoctor.setTextSize(17);
        tvDoctor.setTypeface(null, Typeface.BOLD);
        tvDoctor.setTextColor(DARK_TEXT);

        card.addView(tvDoctor);

        // Specialty
        addCardText(
                card,
                specialty,
                BLUE,
                14
        );

        // Date
        addCardText(
                card,
                "📅 " + formatAppointmentDate(date),
                DARK_TEXT,
                14
        );

        // Time
        addCardText(
                card,
                "🕒 " + time,
                DARK_TEXT,
                14
        );

        // Reason show the reason if exists
        if (reason != null && !reason.trim().isEmpty()) {

            addCardText(
                    card,
                    "Reason: " + reason,
                    GRAY_TEXT,
                    13
            );
        }

        // Appointment status
        TextView tvStatus = new TextView(this);

        tvStatus.setText("Status: " + status);
        tvStatus.setTextSize(13);
        tvStatus.setTypeface(null, Typeface.BOLD);

        tvStatus.setTextColor(
                "Completed".equals(status)
                        ? BLUE
                        : GRAY_TEXT// if the status completed color is blue else color is gris
        );

        LinearLayout.LayoutParams statusParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        statusParams.topMargin = dp(12);

        card.addView(tvStatus, statusParams);

        // Rating button for completed appointments
        if ("Completed".equals(status)) {

            if (!hasReview) {//user n'a pas encore laissé d'avis

                Button btnRate = new Button(this);

                btnRate.setText("★  Rate Doctor");
                btnRate.setAllCaps(false);
                btnRate.setTextColor(WHITE);

                btnRate.setBackgroundTintList(
                        ColorStateList.valueOf(BLUE)
                );

                LinearLayout.LayoutParams buttonParams =
                        new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                dp(48)
                        );

                buttonParams.topMargin = dp(14);//nous ajoutons une marge supérieur

                card.addView(btnRate, buttonParams);//Nous ajoutons le bouton dans la carte.

                btnRate.setOnClickListener(v -> {

                    showRateDoctorDialog(//wa9et user yekliki 3lih n3ayet méthode showRateDoctorDialog
                            appointmentId,
                            doctorName
                    );
                });

            } else {  //Si hasReview vaut true, nous exécutons le else

                TextView tvReviewed = new TextView(this);

                tvReviewed.setText(
                        "✓ You have already reviewed this doctor"
                );

                tvReviewed.setTextColor(BLUE);
                tvReviewed.setTextSize(13);
                tvReviewed.setTypeface(null, Typeface.BOLD);

                LinearLayout.LayoutParams reviewedParams =
                        new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.WRAP_CONTENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT
                        );

                reviewedParams.topMargin = dp(14);

                card.addView(tvReviewed, reviewedParams);//Nous l'ajoutons à la carte
            }
        }

        return card;
    }

    // Add text to appointment card
    private void addCardText(//Elle ajoute uniquement des éléments
                             // de texte à l'intérieur d'une carte
            LinearLayout card,
            String text,
            int color,
            int size) {

        TextView textView = new TextView(this);

        textView.setText(text);
        textView.setTextColor(color);
        textView.setTextSize(size);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.topMargin = dp(8);

        card.addView(textView, params);
    }

    // Appointment card background
    private GradientDrawable createAppointmentBackground() {//créer l'arrière-plan personnalisé de chaque carte de rendez-vous

        GradientDrawable background =
                new GradientDrawable();

        background.setShape(GradientDrawable.RECTANGLE);
        background.setColor(WHITE);
        background.setCornerRadius(dp(16));

        background.setStroke(
                dp(1),
                Color.rgb(220, 232, 238)
        );

        return background;
    }

    // Display rating dialog
    private void showRateDoctorDialog(
            long appointmentId,//identifiant du rendez-vous concerné
            String doctorName) {//nom du médecin à évaluer

        LinearLayout content = new LinearLayout(this);//LinearLayout appelé content.

       // Il servira de conteneur pour les éléments de notre fenêtre : message, étoiles et commentaire.

        content.setOrientation(LinearLayout.VERTICAL);

        content.setPadding(
                dp(20),
                dp(12),
                dp(20),
                dp(8)
        );

        TextView message = new TextView(this);

        message.setText(
                "How was your appointment with " + doctorName + "?"
        );

        message.setTextColor(DARK_TEXT);
        message.setTextSize(15);

        content.addView(message);//Nous ajoutons le message au conteneur content.

        // Rating stars
        RatingBar ratingBar = new RatingBar(this);//RatingBar est un composant Android qui
        // permet de sélectionner une note sous forme d'étoiles.


        ratingBar.setNumStars(5);//Définit le nombre total d'étoiles à 5.
        ratingBar.setStepSize(1);//Définit le pas de sélection à 1 étoile
        ratingBar.setRating(0);//Définit la note initiale à 0

        LinearLayout.LayoutParams ratingParams =//Pour positionner le RatingBar au centre de la fenêtre.
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        ratingParams.gravity = Gravity.CENTER;//Centre le composant horizontalement dans le conteneur.
        ratingParams.topMargin = dp(16);
        ratingParams.bottomMargin = dp(16);

        content.addView(ratingBar, ratingParams);

        // un champ de saisie permettant à l'utilisateur d'écrire un commentaire
        EditText etComment = new EditText(this);

        etComment.setHint("Write a comment (optional)");
        etComment.setMinLines(3);
        etComment.setGravity(Gravity.TOP | Gravity.START);
        etComment.setTextSize(14);
        etComment.setPadding(
                dp(12),
                dp(12),
                dp(12),
                dp(12)
        );

        content.addView(etComment);

        AlertDialog dialog =//Prépare la création d'une fenêtre de dialogue eli bech yothhor feha msg w rating bar w champ commentaire
                new AlertDialog.Builder(this)
                        .setTitle("Rate Doctor")
                        .setView(content)
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Submit", null)
                        .create();

        dialog.setOnShowListener(dialogInterface -> {//Cette instruction définit un écouteur
            // appelé lorsque la fenêtre est affichée.

            dialog.getButton(
                    AlertDialog.BUTTON_POSITIVE//récupère le bouton positif, c'est-à-dire Submit.
            ).setOnClickListener(v -> {//définit ce qui doit se passer lorsque l'utilisateur clique dessus.

                // Get selected rating Récupérer la note sélectionnée
                int rating = Math.round(
                        ratingBar.getRating()
                );

                // IMPORTANT: Check that the user selected at least one star
                if (rating < 1) {

                    Toast.makeText(
                            this,
                            "Please select a rating",
                            Toast.LENGTH_SHORT
                    ).show();

                    return;
                }

                // Get optional comment
                String comment =
                        etComment.getText()
                                .toString()
                                .trim();

                // Save review in database le rslt est stoqué dans saved
                boolean saved =
                        databaseHelper.saveDoctorReview(
                                appointmentId,
                                userId,
                                rating,
                                comment
                        );

                if (saved) {

                    Toast.makeText(
                            this,
                            "Thank you for your review!",
                            Toast.LENGTH_SHORT
                    ).show();

                    dialog.dismiss();

                    loadAppointments();//Recharge la liste des rendez-vous.

                } else {

                    Toast.makeText(
                            this,
                            "Unable to save your review.",
                            Toast.LENGTH_LONG
                    ).show();
                }
            });
        });

        dialog.show(); //Cette instruction affiche réellement la fenêtre à l'écran.
    }

    // Format appointment date
    private String formatAppointmentDate(String date) { //transforme une date stockée dans SQLite en une date plus agréable à lire.

        try {

            SimpleDateFormat inputFormat =
                    new SimpleDateFormat(
                            "yyyy-MM-dd",
                            Locale.US
                    );

            Date parsedDate = inputFormat.parse(date);

            if (parsedDate != null) {

                SimpleDateFormat outputFormat =
                        new SimpleDateFormat(
                                "EEE, dd MMM yyyy",
                                Locale.getDefault()
                        );

                return outputFormat.format(parsedDate);
            }

        } catch (ParseException e) {

            e.printStackTrace();
        }

        return date;
    }

    // Convert dp to pixels
    private int dp(int value) {

        return (int) (
                value * getResources()
                        .getDisplayMetrics()
                        .density + 0.5f
        );
    }
}
