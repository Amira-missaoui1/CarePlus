
package com.example.careplus;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.LinearLayout;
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

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class BookAppointmentActivity extends AppCompatActivity {

    private DatabaseHelper databaseHelper;

    private long userId;
    private int doctorId;

    private LinearLayout layoutSpecialtySelection;//section Choose a Specialty.
    private LinearLayout layoutBooking;//représente toute la section de réservation du rendez-vous
    //Elle contient plusieurs éléments :
    //1. Les informations du médecin sélectionné
    //2. Le choix de la date
    //3. Le choix de l'heure
    //4. Le motif du rendez-vous
    //5. Le bouton Confirm Appointment

    private GridLayout layoutSpecialties;// variable qui représente la Cartes des spécialités
    private GridLayout layoutAvailableDates; //Cartes des dates
    private GridLayout layoutAvailableTimes;//Cartes des horaires

    private TextView tvNoAvailableDates;//message lorsqu'aucune date n'est disponible.
    private TextView tvNoAvailableTimes;//message lorsqu'aucun horaire n'est disponible.

    private TextView tvSelectedDoctor;//nom du médecin choisi.
    private TextView tvSelectedDoctorSpecialty;//spécialité du médecin choisi.

    private EditText etAppointmentReason;//champ de saisie du motif de consultation.

    private Button btnFindDoctors;
    private Button btnConfirmAppointment;

    private String selectedSpecialty = null;//Ces 3 variables mémorisent le choix de user
    private String selectedDate = null;
    private String selectedTime = null;

    // Notification permission launcher
    private ActivityResultLauncher<String>
            notificationPermissionLauncher;

    private final int BLUE = Color.rgb(36, 123, 160);//les couleurs utilisées pour personnaliser les cartes et les textes.
    private final int LIGHT_BLUE = Color.rgb(234, 244, 248);
    private final int DARK_TEXT = Color.rgb(36, 55, 70);
    private final int GRAY_TEXT = Color.rgb(113, 130, 150);
    private final int WHITE = Color.WHITE;


    // =====================================================
    // ON CREATE
    // =====================================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Register notification permission launcher
        notificationPermissionLauncher =
                registerForActivityResult(//enregistre un mécanisme permettant de demander
                        // une permission et de récupérer le résultat.
                        new ActivityResultContracts.RequestPermission(),//indique que nous demandons une permission
                        isGranted -> {//contient le résultat de la demande

                            if (isGranted) {

                                Toast.makeText(//L'application affiche un Toast indiquant que les notifications sont activées.
                                        this,
                                        "Notifications enabled!",
                                        Toast.LENGTH_SHORT
                                ).show();

                            } else {//L'application affiche un message indiquant que les notifications sont désactivées.

                                Toast.makeText(
                                        this,
                                        "Notifications are disabled.",
                                        Toast.LENGTH_SHORT
                                ).show();
                            }
                        }
                );

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_book_appointment);//permet de charger le fichier XML correspondant à notre Activity

        databaseHelper = new DatabaseHelper(this);

        userId = getIntent().getLongExtra("USER_ID", -1);
        doctorId = getIntent().getIntExtra("DOCTOR_ID", -1);

        // Create CarePlus notification channel
        NotificationHelper.createNotificationChannel(this);//Cette instruction demande à notre classe NotificationHelper
        // de créer le canal de notification de CarePlus.

        initializeViews();//Cette méthode associe les variables Java aux composants du XML.

        if (doctorId != -1) {//L'application affiche la section Book Your Appointment,
            // avec les informations du médecin et les options de réservation.
            showBookingScreen();
        } else {
            showSpecialtyScreen();//L'application affiche la section de sélection des spécialités,
            // afin que l'utilisateur puisse commencer sa recherche de médecin.
        }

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


    // =====================================================
    // REQUEST NOTIFICATION PERMISSION
    // =====================================================

    private void requestNotificationPermissionIfNeeded() {//Cette méthode sert à vérifier si l'application CarePlus
        // a le droit d'envoyer des notifications à l'utilisateur.

        if (Build.VERSION.SDK_INT >= 33) {//vérifier la version Android depuis Android 13,
            // les applications doivent demander explicitement l'autorisation d'envoyer des notifications.


            if (ContextCompat.checkSelfPermission(//Si l'autorisation de notification n'est pas accordée
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED) {

                notificationPermissionLauncher.launch(//lance la demande de permission Android.
                        Manifest.permission.POST_NOTIFICATIONS
                );
            }
        }
    }


    // =====================================================
    // INITIALIZE VIEWS
    // =====================================================

    private void initializeViews() {//faire le lien entre les composants définis
        // dans le fichier XML et les variables Java.

        layoutSpecialtySelection =
                findViewById(R.id.layoutSpecialtySelection);

        layoutBooking =
                findViewById(R.id.layoutBooking);

        layoutSpecialties =
                findViewById(R.id.layoutSpecialties);

        layoutAvailableDates =
                findViewById(R.id.layoutAvailableDates);

        layoutAvailableTimes =
                findViewById(R.id.layoutAvailableTimes);

        tvNoAvailableDates =
                findViewById(R.id.tvNoAvailableDates);

        tvNoAvailableTimes =
                findViewById(R.id.tvNoAvailableTimes);

        tvSelectedDoctor =
                findViewById(R.id.tvSelectedDoctor);

        tvSelectedDoctorSpecialty =
                findViewById(R.id.tvSelectedDoctorSpecialty);

        etAppointmentReason =
                findViewById(R.id.etAppointmentReason);

        btnFindDoctors =
                findViewById(R.id.btnFindDoctors);

        btnConfirmAppointment =
                findViewById(R.id.btnConfirmAppointment);
    }


    // =====================================================
    // SCREEN 1: CHOOSE A SPECIALTY
    // =====================================================

    private void showSpecialtyScreen() {
        //dans notre fichier XML, nous avons deux grandes sections :
        //- layoutSpecialtySelection : sélection d'une spécialité.
        //- layoutBooking : réservation du rendez-vous.

        layoutSpecialtySelection.setVisibility(View.VISIBLE);//Ici, nous avons  afficher la première
        layoutBooking.setVisibility(View.GONE);// et masquer la deuxième.

        selectedSpecialty = null;//aucune spécialité n'est actuellement sélectionnée.

        // Parce que l'utilisateur commence une nouvelle sélection.

        layoutSpecialties.removeAllViews();//supprime tous les composants graphiques qui
        // se trouvent dans layoutSpecialtie

        btnFindDoctors.setEnabled(false);//empêche l'utilisateur de cliquer sur le bouton
        //Parce que l'utilisateur doit d'abord choisir une spécialité avant de rechercher un médecin.
        btnFindDoctors.setAlpha(0.5f);//rend le bouton visuellement plus transparent.

        ArrayList<String> specialties =//Récupérer les spécialités depuis la base de données
                databaseHelper.getAllSpecialties();

        if (specialties.isEmpty()) {

            TextView emptyMessage = new TextView(this);

            emptyMessage.setText(
                    "No specialties available at the moment."
            );

            emptyMessage.setTextColor(GRAY_TEXT);
            emptyMessage.setTextSize(14);
            emptyMessage.setGravity(Gravity.CENTER);

            emptyMessage.setPadding(
                    dp(10), dp(20), dp(10), dp(20)
            );

            layoutSpecialties.addView(emptyMessage);

        } else {//des spécialités sont disponibles

            for (String specialty : specialties) {//nous parcourons toutes les spécialités avec une boucle for-each.

                LinearLayout card =
                        createSpecialtyCard(specialty);//Elle reçoit le nom de la spécialité et
                // retourne un LinearLayout personnalisé contenant :
                // Une icône.
                 //Le nom de la spécialité

                GridLayout.LayoutParams params =//LayoutParams.

                        //Son rôle est de définir comment la carte doit être positionnée et dimensionnée dans le GridLayout
                        new GridLayout.LayoutParams();

                params.width = 0;
                params.height = dp(112);

                params.columnSpec = GridLayout.spec(
                        GridLayout.UNDEFINED, 1f
                );

                params.rowSpec = GridLayout.spec(
                        GridLayout.UNDEFINED
                );

                params.setMargins(
                        dp(5), dp(5), dp(5), dp(5)
                );

                layoutSpecialties.addView(card, params);

                card.setOnClickListener(v -> {//Gérer le clic sur une carte

                    selectedSpecialty = specialty;//Enregistrer la spécialité choisie

                    updateSpecialtySelection();//Cette méthode actualise l'apparence des cartes pour
                    // distinguer la spécialité sélectionnée des autres

                    btnFindDoctors.setEnabled(true);//Maintenant qu'une spécialité est sélectionnée :
                    // Le bouton devient cliquable.
                    btnFindDoctors.setAlpha(1f);
                });
            }
        }

        // FIND DOCTORS BUTTON
        btnFindDoctors.setOnClickListener(v -> {

            if (selectedSpecialty == null) {

                Toast.makeText(
                        this,
                        "Please choose a specialty",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }

            if (userId <= 0) {//vérifions que nous avons bien un identifiant utilisateur valide.

                Toast.makeText(
                        this,
                        "User information is missing. Please log in again.",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }

            Intent intent = new Intent(
                    BookAppointmentActivity.this,
                    DoctorListActivity.class
            );

            intent.putExtra("SPECIALTY", selectedSpecialty);
            intent.putExtra("USER_ID", userId);

            startActivity(intent);
        });
    }


    // =====================================================
    // CREATE A SPECIALTY CARD
    // =====================================================

    private LinearLayout createSpecialtyCard(String specialty) {//explique comment CarePlus construit
        // visuellement une carte de spécialité médicale.

        LinearLayout card = new LinearLayout(this);
        //LinearLayout : un conteneur permettant d'organiser plusieurs composants.

        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);

        card.setPadding(
                dp(8), dp(10), dp(8), dp(10)
        );

        card.setBackground(
                createSpecialtyBackground(false)
        );

        card.setTag(specialty);//permet d'associer une information à un composant graphique.
        // exemple : card.setTag("Neurology") = La carte conserve donc cette information

        // SPECIALTY ICON
        TextView icon = new TextView(this);

        icon.setText(getSpecialtyIcon(specialty));
        icon.setTextSize(30);
        icon.setGravity(Gravity.CENTER);

        card.addView(icon);

        // SPECIALTY NAME
        TextView name = new TextView(this);

        name.setText(specialty);
        name.setTextSize(14);
        name.setTypeface(null, Typeface.BOLD);
        name.setTextColor(DARK_TEXT);
        name.setGravity(Gravity.CENTER);
        name.setMaxLines(2);

        LinearLayout.LayoutParams nameParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        nameParams.topMargin = dp(8);

        card.addView(name, nameParams);

        return card;
    }


    // =====================================================
    // ASSOCIATE AN ICON WITH EACH SPECIALTY
    // =====================================================

    private String getSpecialtyIcon(String specialty) {//permet de choisir automatiquement une icône
        // (emoji) en fonction de la spécialité médicale.

        String value = specialty.toLowerCase(Locale.ROOT);

        if (value.contains("cardio"))
            return "❤️";

        if (value.contains("neuro"))
            return "🧠";

        if (value.contains("pediatr"))
            return "👶";

        if (value.contains("ophthal") || value.contains("eye"))
            return "👁️";

        if (value.contains("dermat"))
            return "✨";

        if (value.contains("dent"))
            return "🦷";

        if (value.contains("ortho"))
            return "🦴";

        if (value.contains("general"))
            return "🩺";

        if (value.contains("gynec"))
            return "🌸";

        return "⚕️";
    }


    // =====================================================
    // CREATE SPECIALTY CARD BACKGROUND
    // =====================================================

    private GradientDrawable createSpecialtyBackground(//permet de créer et de personnaliser l'arrière-plan des cartes de spécialités,
                                                       // en fonction de leur état : sélectionnée ou non sélectionnée.
            boolean selected) {

        GradientDrawable background =
                new GradientDrawable();

        background.setShape(GradientDrawable.RECTANGLE);
        background.setCornerRadius(dp(16));

        if (selected) {

            background.setColor(LIGHT_BLUE);
            background.setStroke(dp(2), BLUE);

        } else {

            background.setColor(WHITE);

            background.setStroke(
                    dp(1),
                    Color.rgb(220, 230, 235)
            );
        }

        return background;
    }


    // =====================================================
    // UPDATE SELECTED SPECIALTY
    // =====================================================

    private void updateSpecialtySelection() {//permet de mettre à jour visuellement les cartes des spécialités lorsqu'un utilisateur en sélectionne une.

       // C'est elle qui permet de distinguer la carte sélectionnée des autres cartes

        for (int i = 0;
             i < layoutSpecialties.getChildCount();
             i++) {

            View child = layoutSpecialties.getChildAt(i);

            if (!(child instanceof LinearLayout)) {
                continue;
            }

            LinearLayout card = (LinearLayout) child;

            String specialty = (String) card.getTag();

            boolean selected =
                    specialty.equals(selectedSpecialty);

            card.setBackground(
                    createSpecialtyBackground(selected)
            );

            TextView name =
                    (TextView) card.getChildAt(1);

            name.setTextColor(
                    selected ? BLUE : DARK_TEXT
            );
        }
    }


    // =====================================================
    // SCREEN 2: BOOK AN APPOINTMENT
    // =====================================================

    private void showBookingScreen() { //permet d'afficher l'interface de réservation d'un
        // rendez-vous après que l'utilisateur a choisi un médecin.

        layoutSpecialtySelection.setVisibility(View.GONE);//La sélection des spécialités disparaît.
        layoutBooking.setVisibility(View.VISIBLE);//L'interface de réservation devient visible.

        String doctorName =
                getIntent().getStringExtra("DOCTOR_NAME");

        String doctorSpecialty =
                getIntent().getStringExtra("DOCTOR_SPECIALTY");

        tvSelectedDoctor.setText(//Afficher les informations du médecin
                doctorName != null ? doctorName : "Selected doctor"
        );

        tvSelectedDoctorSpecialty.setText(
                doctorSpecialty != null ? doctorSpecialty : ""
        );

        if (userId <= 0) {//vérifie que l'identifiant de l'utilisateur est valide.

            Toast.makeText(
                    this,
                    "User information is missing. Please log in again.",
                    Toast.LENGTH_LONG
            ).show();

            finish();
            return;
        }

        // Request permission to display notifications vérifier si
        // l'application possède l'autorisation d'afficher des notifications
        requestNotificationPermissionIfNeeded();

        loadAvailableDates();//Charger les dates disponibles

        btnConfirmAppointment.setOnClickListener(v ->
                confirmAppointment()
        );
    }


    // =====================================================
    // LOAD AVAILABLE DATES
    // =====================================================

    private void loadAvailableDates() {//permet de récupérer les dates disponibles
        // pour le médecin sélectionné et de les afficher sous forme de cartes cliquables

        selectedDate = null;
        selectedTime = null;

        layoutAvailableDates.removeAllViews();//supprime tous les composants graphiques contenus dans un layout.
        layoutAvailableTimes.removeAllViews();

        tvNoAvailableTimes.setVisibility(View.GONE);//Cette instruction masque le TextView qui affiche un message concernant les horaires.

      //  Pourquoi ?
       //Parce que nous allons commencer par charger les dates. Nous ne voulons pas conserver un ancien message d'une sélection précédente.

        ArrayList<String> dates =
                databaseHelper.getAvailableDates(doctorId);

        if (dates.isEmpty()) {

            tvNoAvailableDates.setText(
                    "No available dates for this doctor."
            );

            tvNoAvailableDates.setVisibility(View.VISIBLE);//Nous rendons ce message visible.
            tvNoAvailableTimes.setVisibility(View.GONE);//Nous masquons le message concernant les horaires
            //Parce que si aucune date n'est disponible, il n'y a aucune raison d'afficher des horaires

            return;
        }

        tvNoAvailableDates.setVisibility(View.GONE);//Cette instruction est exécutée
        // uniquement si la liste n'est pas vide
        //Elle masque le message
        //No available dates for this doctor.
        for (String date : dates) {//Cette boucle permet de parcourir
            // les éléments de notre ArrayList un par un.

            TextView dateCard = createOptionCard(//Créer une carte pour chaque date
                    formatDate(date),
                    false
            );

            GridLayout.LayoutParams params =
                    createGridParams(3);

            layoutAvailableDates.addView(dateCard, params);

            dateCard.setOnClickListener(v -> {

                selectedDate = date;
                selectedTime = null;

                updateDateSelection();

                loadAvailableTimes(date);
            });
        }

        tvNoAvailableTimes.setText(
                "Choose a date to see available times."
        );

        tvNoAvailableTimes.setVisibility(View.VISIBLE);
    }


    // =====================================================
    // LOAD AVAILABLE TIMES FOR A SELECTED DATE
    // =====================================================

    private void loadAvailableTimes(String date) {//permet de récupérer et afficher les horaires
        // disponibles pour un médecin à une date précise.

        selectedTime = null;

        layoutAvailableTimes.removeAllViews();//On supprime les anciens horaires affichés pour
        // éviter de conserver ceux de la date précédente.

        ArrayList<String> times =//Récupérer les horaires depuis SQLite
                databaseHelper.getAvailableTimeSlots(
                        doctorId,
                        date
                );

        if (times.isEmpty()) {

            tvNoAvailableTimes.setText(
                    "No available times for this date."
            );

            tvNoAvailableTimes.setVisibility(View.VISIBLE);

            return;
        }

        tvNoAvailableTimes.setVisibility(View.GONE);//Masquer les messages si les horaires existent

        for (String time : times) {//On parcourt chaque horaire de la liste.

            TextView timeCard = createOptionCard(//Pour chaque horaire, On crée une carte contenant l'horaire.
                    time,
                    false
            );

            GridLayout.LayoutParams params =
                    createGridParams(2);

            layoutAvailableTimes.addView(timeCard, params);

            timeCard.setOnClickListener(v -> {

                selectedTime = time;

                updateTimeSelection(); //On actualise l'apparence des cartes pour mettre en évidence l'horaire sélectionné.
            });
        }
    }


    // =====================================================
    // CREATE A SELECTABLE DATE OR TIME CARD
    // UPDATED DESIGN
    // =====================================================

    private TextView createOptionCard(//permet de créer une carte visuelle (TextView) qui sera utilisée pour afficher une
                                      // date ou un créneau horaire disponible dans l'écran de réservation.
            String text,
            boolean selected) {

        TextView card = new TextView(this);//crée un nouveau composant TextView.

        card.setText(text);

        boolean isDate = text.contains("\n");//Déterminer si le texte représente une date

        card.setTextColor(
                selected ? WHITE : DARK_TEXT
        );

        card.setTextSize(isDate ? 13 : 14);
        card.setTypeface(null, Typeface.BOLD);
        card.setGravity(Gravity.CENTER);

        card.setPadding(
                dp(6),
                dp(10),
                dp(6),
                dp(10)
        );

        card.setMinHeight(
                dp(isDate ? 76 : 58)
        );

        if (isDate) {
            card.setLineSpacing(dp(4), 1f);
        }

        card.setBackground(
                createCardBackground(selected)
        );

        card.setElevation(dp(selected ? 4 : 2));

        card.setClickable(true);
        card.setFocusable(true);

        return card;
    }


    // =====================================================
    // CREATE DATE AND TIME CARD BACKGROUND
    // UPDATED DESIGN
    // =====================================================

    private GradientDrawable createCardBackground(//crée l'arrière-plan des cartes de dates et
                                                  // des cartes d'heures dans l'écran de réservation
            boolean selected) {

        GradientDrawable background =
                new GradientDrawable();

        background.setShape(GradientDrawable.RECTANGLE);
        background.setCornerRadius(dp(16));

        if (selected) {

            background.setColor(BLUE);
            background.setStroke(dp(2), BLUE);

        } else {

            background.setColor(WHITE);

            background.setStroke(
                    dp(1),
                    Color.rgb(220, 232, 238)
            );
        }

        return background;
    }


    // =====================================================
    // GRID LAYOUT PARAMETERS
    // UPDATED HEIGHT AND SPACING
    // =====================================================

    private GridLayout.LayoutParams createGridParams(
            int columnCount) {

        GridLayout.LayoutParams params =
                new GridLayout.LayoutParams();

        params.width = 0;

        params.height = dp(
                columnCount == 3 ? 76 : 58
        );

        params.columnSpec = GridLayout.spec(
                GridLayout.UNDEFINED,
                1f
        );

        params.rowSpec = GridLayout.spec(
                GridLayout.UNDEFINED
        );

        params.setMargins(
                dp(5),
                dp(6),
                dp(5),
                dp(6)
        );

        return params;
    }


    // =====================================================
    // UPDATE SELECTED DATE CARD
    // =====================================================

    private void updateDateSelection() {//permet de mettre à jour l'apparence des cartes
        // de dates lorsqu'un utilisateur sélectionne une date.

        ArrayList<String> dates =
                databaseHelper.getAvailableDates(doctorId);

        for (int i = 0;
             i < layoutAvailableDates.getChildCount();
             i++) {

            TextView card = (TextView)
                    layoutAvailableDates.getChildAt(i);

            String date = dates.get(i);

            boolean isSelected =
                    date.equals(selectedDate);

            card.setTextColor(
                    isSelected ? WHITE : DARK_TEXT
            );

            card.setBackground(
                    createCardBackground(isSelected)
            );

            card.setElevation(
                    dp(isSelected ? 4 : 2)
            );
        }
    }


    // =====================================================
    // UPDATE SELECTED TIME CARD
    // =====================================================

    private void updateTimeSelection() {//lorsqu'un utilisateur choisit une heure,
        // cette heure apparaît en bleu et les autres restent en blanc.

        ArrayList<String> times =
                databaseHelper.getAvailableTimeSlots(
                        doctorId,
                        selectedDate
                );

        for (int i = 0;
             i < layoutAvailableTimes.getChildCount();
             i++) {

            TextView card = (TextView)
                    layoutAvailableTimes.getChildAt(i);

            String time = times.get(i);

            boolean isSelected =
                    time.equals(selectedTime);

            card.setTextColor(
                    isSelected ? WHITE : DARK_TEXT
            );

            card.setBackground(
                    createCardBackground(isSelected)
            );

            card.setElevation(
                    dp(isSelected ? 4 : 2)
            );
        }
    }


    // =====================================================
    // FORMAT DATE: yyyy-MM-dd -> Mon / 02 Dec
    // =====================================================

    private String formatDate(String date) {

        try {

            SimpleDateFormat inputFormat =
                    new SimpleDateFormat(
                            "yyyy-MM-dd",
                            Locale.US
                    );

            inputFormat.setLenient(false);

            Date parsedDate = inputFormat.parse(date);

            if (parsedDate != null) {

                SimpleDateFormat outputFormat =
                        new SimpleDateFormat(
                                "EEE\ndd MMM",
                                Locale.getDefault()
                        );

                return outputFormat.format(parsedDate);
            }

        } catch (ParseException e) {

            e.printStackTrace();
        }

        return date;
    }//permet de transformer une date récupérée depuis SQLite
    // en une date plus agréable à lire dans l'interface de CarePlus.


    // =====================================================
    // CONVERT DP TO PIXELS
    // =====================================================

    private int dp(int value) {

        return (int) (
                value * getResources()
                        .getDisplayMetrics()
                        .density + 0.5f
        );
    }


    // =====================================================
    // CONFIRM AND SAVE APPOINTMENT
    // =====================================================

    private void confirmAppointment() {//valider et d'enregistrer un rendez-vous dans la base de données

        if (selectedDate == null) {

            Toast.makeText(
                    this,
                    "Please choose a date",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        if (selectedTime == null) {

            Toast.makeText(
                    this,
                    "Please choose an available time",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        String reason =//Récupérer le motif du rendez-vous
                etAppointmentReason.getText()
                        .toString()
                        .trim();

        long appointmentId =//Enregistrer le rendez-vous dans SQLite
                databaseHelper.bookAppointment(
                        userId,
                        doctorId,
                        selectedDate,
                        selectedTime,
                        reason
                );

        if (appointmentId != -1) {//Vérifier si l'enregistrement a réussi

            // Get the selected doctor's name
            //Pourquoi ? Parce que le rappel pourra afficher le nom du médecin concerné.
            String doctorName =
                    tvSelectedDoctor.getText().toString().trim();

            // Schedule reminder 24 hours before appointment
            //programmer un rappel associé au rendez-vous
            boolean reminderScheduled =
                    AppointmentReminderScheduler.scheduleTestReminder(
                            this,
                            appointmentId,
                            userId,
                            doctorName,
                            selectedDate,
                            selectedTime
                    );
            String message;

            if (reminderScheduled) {

                message =
                        "Appointment booked successfully! " +
                                "Your reminder has been scheduled.";

            } else {

                message =
                        "Appointment booked successfully, " +
                                "but the reminder could not be scheduled.";
            }

            Toast.makeText(
                    this,
                    message,
                    Toast.LENGTH_LONG
            ).show();

            finish();

        } else {

            Toast.makeText(
                    this,
                    "This time slot is no longer available. Please choose another.",
                    Toast.LENGTH_LONG
            ).show();

            loadAvailableDates();
        }
    }
}
