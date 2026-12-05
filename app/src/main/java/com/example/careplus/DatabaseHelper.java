package com.example.careplus;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.spec.KeySpec;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class DatabaseHelper extends SQLiteOpenHelper {

    // Database information
    private static final String DATABASE_NAME = "careplus.db";
    private static final int DATABASE_VERSION = 5;

    // Users table
    private static final String TABLE_USERS = "users";

    private static final String COL_ID = "id";
    private static final String COL_FIRST_NAME = "first_name";
    private static final String COL_LAST_NAME = "last_name";
    private static final String COL_EMAIL = "email";
    private static final String COL_PASSWORD = "password_hash";

    // Medical profile table
    private static final String TABLE_MEDICAL = "medical_profiles";

    // Medications table
    private static final String TABLE_MEDICATIONS = "medications";

    public static final int REGISTER_SUCCESS = 1;
    public static final int REGISTER_EMAIL_EXISTS = 0;
    public static final int REGISTER_ERROR = -1;

    // Constructor
    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    // Enable foreign keys
    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    // Create database tables
    @Override
    public void onCreate(SQLiteDatabase db) {

        // Create users table
        String CREATE_USERS_TABLE =
                "CREATE TABLE " + TABLE_USERS + " (" +
                        COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        COL_FIRST_NAME + " TEXT NOT NULL, " +
                        COL_LAST_NAME + " TEXT NOT NULL, " +
                        COL_EMAIL + " TEXT NOT NULL COLLATE NOCASE UNIQUE, " +
                        COL_PASSWORD + " TEXT NOT NULL" +
                        ")";

        db.execSQL(CREATE_USERS_TABLE);

        // Create existing medical tables
        createMedicalTables(db);

        // Create medication reminder times table
        createMedicationReminderTimesTable(db);

        // Create appointment management tables
        createAppointmentTables(db);

        // Create doctor availability table
        createDoctorAvailabilityTable(db);
    }

    // Create medical profile and medications tables
    private void createMedicalTables(SQLiteDatabase db) {

        // Medical profile: one profile per user
        String CREATE_MEDICAL_TABLE =
                "CREATE TABLE IF NOT EXISTS " + TABLE_MEDICAL + " (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "user_id INTEGER NOT NULL UNIQUE, " +
                        "date_of_birth TEXT, " +
                        "height REAL, " +
                        "weight REAL, " +
                        "blood_group TEXT, " +
                        "allergies TEXT, " +
                        "chronic_conditions TEXT, " +
                        "previous_surgeries TEXT, " +
                        "emergency_name TEXT, " +
                        "emergency_phone TEXT, " +
                        "emergency_relationship TEXT, " +
                        "FOREIGN KEY(user_id) REFERENCES " +
                        TABLE_USERS + "(" + COL_ID + ") ON DELETE CASCADE" +
                        ")";

        db.execSQL(CREATE_MEDICAL_TABLE);

        // Medications: several medications per user
        String CREATE_MEDICATIONS_TABLE =
                "CREATE TABLE IF NOT EXISTS " + TABLE_MEDICATIONS + " (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "user_id INTEGER NOT NULL, " +
                        "medication_name TEXT NOT NULL, " +
                        "dosage TEXT, " +
                        "frequency TEXT, " +
                        "FOREIGN KEY(user_id) REFERENCES " +
                        TABLE_USERS + "(" + COL_ID + ") ON DELETE CASCADE" +
                        ")";

        db.execSQL(CREATE_MEDICATIONS_TABLE);
    }

    // Create a table for daily medication reminder times
    private void createMedicationReminderTimesTable(SQLiteDatabase db) {

        String CREATE_REMINDER_TIMES_TABLE =
                "CREATE TABLE IF NOT EXISTS medication_reminder_times (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "medication_id INTEGER NOT NULL, " +
                        "reminder_time TEXT NOT NULL, " +
                        "FOREIGN KEY(medication_id) REFERENCES medications(id) " +
                        "ON DELETE CASCADE, " +
                        "UNIQUE(medication_id, reminder_time)" +
                        ")";

        db.execSQL(CREATE_REMINDER_TIMES_TABLE);

        // Index to improve medication reminder searches
        db.execSQL(
                "CREATE INDEX IF NOT EXISTS idx_medication_reminder_times " +
                        "ON medication_reminder_times(medication_id)"
        );
    }

    // Upgrade database without deleting existing users
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion,
                          int newVersion) {

        if (oldVersion < 2) {
            createMedicalTables(db);
        }

        if (oldVersion < 3) {
            createAppointmentTables(db);
        }

        if (oldVersion < 4) {
            createDoctorAvailabilityTable(db);
        }

        if (oldVersion < 5) {
            createMedicationReminderTimesTable(db);
        }
    }

    // Generate a salted password hash
    private String hashPassword(String password, byte[] salt)
            throws Exception {

        KeySpec spec = new PBEKeySpec(
                password.toCharArray(),
                salt,
                120000,
                256
        );

        try {
            SecretKeyFactory factory =
                    SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1");

            byte[] hash = factory.generateSecret(spec).getEncoded();

            StringBuilder result = new StringBuilder();

            for (byte b : salt) {
                result.append(String.format("%02x", b & 0xff));
            }

            result.append(":");

            for (byte b : hash) {
                result.append(String.format("%02x", b & 0xff));
            }

            return result.toString();

        } finally {
            ((PBEKeySpec) spec).clearPassword();
        }
    }

    // Register a new user
    public int registerUser(String firstName, String lastName,
                            String email, String password) {

        SQLiteDatabase db = this.getWritableDatabase();

        Cursor cursor = db.query(
                TABLE_USERS,
                new String[]{COL_ID},
                COL_EMAIL + " = ?",
                new String[]{email.trim()},
                null, null, null
        );

        boolean emailExists = cursor.moveToFirst();
        cursor.close();

        if (emailExists) {
            return REGISTER_EMAIL_EXISTS;
        }

        try {
            // Generate a random salt
            byte[] salt = new byte[16];
            new SecureRandom().nextBytes(salt);

            // Hash the password
            String passwordHash = hashPassword(password, salt);

            // Prepare user data
            ContentValues values = new ContentValues();
            values.put(COL_FIRST_NAME, firstName.trim());
            values.put(COL_LAST_NAME, lastName.trim());
            values.put(COL_EMAIL, email.trim());
            values.put(COL_PASSWORD, passwordHash);

            // Insert user into database
            long result = db.insert(TABLE_USERS, null, values);

            if (result != -1) {
                return REGISTER_SUCCESS;
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return REGISTER_ERROR;
    }

    // Verify user login
    public boolean checkUser(String email, String password) {

        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.query(
                TABLE_USERS,
                new String[]{COL_PASSWORD},
                COL_EMAIL + " = ?",
                new String[]{email.trim()},
                null, null, null
        );

        if (cursor.moveToFirst()) {

            String storedPasswordHash = cursor.getString(0);
            cursor.close();

            try {
                String[] parts = storedPasswordHash.split(":");

                byte[] salt = hexToBytes(parts[0]);

                String calculatedHash = hashPassword(password, salt);

                return MessageDigest.isEqual(
                        calculatedHash.getBytes("UTF-8"),
                        storedPasswordHash.getBytes("UTF-8")
                );

            } catch (Exception e) {
                e.printStackTrace();
                return false;
            }
        }

        cursor.close();
        return false;
    }

    // Get the first name of a user using their email
    public String getUserFirstName(String email) {

        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.query(
                TABLE_USERS,
                new String[]{COL_FIRST_NAME},
                COL_EMAIL + " = ?",
                new String[]{email.trim()},
                null, null, null
        );

        String firstName = null;

        if (cursor.moveToFirst()) {
            firstName = cursor.getString(0);
        }

        cursor.close();

        return firstName;
    }

    // Get the ID of a user using their email
    public long getUserIdByEmail(String email) {

        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.query(
                TABLE_USERS,
                new String[]{COL_ID},
                COL_EMAIL + " = ?",
                new String[]{email.trim()},
                null, null, null
        );

        long userId = -1;

        if (cursor.moveToFirst()) {
            userId = cursor.getLong(0);
        }

        cursor.close();

        return userId;
    }

    // Convert hexadecimal string to byte array
    private byte[] hexToBytes(String hex) {

        byte[] bytes = new byte[hex.length() / 2];

        for (int i = 0; i < bytes.length; i++) {
            int index = i * 2;

            bytes[i] = (byte) Integer.parseInt(
                    hex.substring(index, index + 2),
                    16
            );
        }

        return bytes;
    }

    public boolean saveBasicInformation(
            long userId,
            String dateOfBirth,
            double height,
            double weight,
            String bloodGroup) {

        SQLiteDatabase db = this.getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("user_id", userId);
        values.put("date_of_birth", dateOfBirth);
        values.put("height", height);
        values.put("weight", weight);
        values.put("blood_group", bloodGroup);

        // Check if this user already has a medical profile
        Cursor cursor = db.query(
                "medical_profiles",
                new String[]{"id"},
                "user_id = ?",
                new String[]{String.valueOf(userId)},
                null,
                null,
                null
        );

        boolean exists = cursor.moveToFirst();
        cursor.close();

        long result;

        if (exists) {
            // Update existing profile
            result = db.update(
                    "medical_profiles",
                    values,
                    "user_id = ?",
                    new String[]{String.valueOf(userId)}
            );
        } else {
            // Insert new profile
            result = db.insert("medical_profiles", null, values);
        }

        return result != -1;
    }

    public boolean saveMedicalHistory(
            long userId,
            String allergies,
            String chronicConditions,
            String previousSurgeries) {

        SQLiteDatabase db = this.getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("allergies", allergies);
        values.put("chronic_conditions", chronicConditions);
        values.put("previous_surgeries", previousSurgeries);

        int result = db.update(
                "medical_profiles",
                values,
                "user_id = ?",
                new String[]{String.valueOf(userId)}
        );

        return result >= 0;
    }

    public boolean saveEmergencyContact(
            long userId,
            String emergencyName,
            String emergencyPhone,
            String emergencyRelationship) {

        SQLiteDatabase db = this.getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("emergency_name", emergencyName);
        values.put("emergency_phone", emergencyPhone);
        values.put("emergency_relationship", emergencyRelationship);

        int result = db.update(
                "medical_profiles",
                values,
                "user_id = ?",
                new String[]{String.valueOf(userId)}
        );

        return result > 0;
    }

    public boolean addMedication(
            long userId,
            String medicationName,
            String dosage,
            String frequency) {

        SQLiteDatabase db = this.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("user_id", userId);
        values.put("medication_name", medicationName);
        values.put("dosage", dosage);
        values.put("frequency", frequency);

        long result = db.insert(TABLE_MEDICATIONS, null, values);

        return result != -1;
    }

    public String getUserFirstNameById(long userId) {

        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT first_name FROM users WHERE id = ?",
                new String[]{String.valueOf(userId)}
        );

        String firstName = null;

        if (cursor.moveToFirst()) {
            firstName = cursor.getString(0);
        }

        cursor.close();
        return firstName;
    }

    // Get the medical profile of a user
    public Cursor getMedicalProfile(long userId) {

        SQLiteDatabase db = this.getReadableDatabase();

        return db.query(
                "medical_profiles",
                null,
                "user_id = ?",
                new String[]{String.valueOf(userId)},
                null,
                null,
                null
        );
    }

    // Get all medications of a user
    public Cursor getMedications(long userId) {

        SQLiteDatabase db = this.getReadableDatabase();

        return db.query(
                "medications",
                null,
                "user_id = ?",
                new String[]{String.valueOf(userId)},
                null,
                null,
                "medication_name ASC"
        );
    }

    // Ajouter un médicament depuis l'écran de modification
    public boolean insertMedicationForEdit(long userId, String name,
                                           String dosage, String frequency) {

        SQLiteDatabase db = this.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("user_id", userId);
        values.put("medication_name", name);
        values.put("dosage", dosage);
        values.put("frequency", frequency);

        return db.insert("medications", null, values) != -1;
    }

    // Modifier un médicament existant
    public boolean updateMedication(long medicationId, String name,
                                    String dosage, String frequency) {

        SQLiteDatabase db = this.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("medication_name", name);
        values.put("dosage", dosage);
        values.put("frequency", frequency);

        return db.update(
                "medications",
                values,
                "id = ?",
                new String[]{String.valueOf(medicationId)}
        ) >= 0;
    }

    // Supprimer un médicament
    public boolean deleteMedication(long medicationId) {

        SQLiteDatabase db = this.getWritableDatabase();

        return db.delete(
                "medications",
                "id = ?",
                new String[]{String.valueOf(medicationId)}
        ) >= 0;
    }

    // Delete a user's medical profile and associated medications
    // Delete only the medical profile
// Keep the user's medications independent
    public boolean deleteMedicalProfile(long userId) {

        if (userId <= 0) {
            return false;
        }

        SQLiteDatabase db = this.getWritableDatabase();

        int result = db.delete(
                "medical_profiles",
                "user_id = ?",
                new String[]{String.valueOf(userId)}
        );

        return result > 0;
    }
    // Create doctors, appointments and reviews tables
    private void createAppointmentTables(SQLiteDatabase db) {

        // DOCTORS TABLE
        String CREATE_DOCTORS_TABLE =
                "CREATE TABLE IF NOT EXISTS doctors (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "first_name TEXT NOT NULL, " +
                        "last_name TEXT NOT NULL, " +
                        "specialty TEXT NOT NULL, " +
                        "clinic_name TEXT, " +
                        "address TEXT, " +
                        "phone TEXT, " +
                        "latitude REAL, " +
                        "longitude REAL, " +
                        "photo_url TEXT, " +
                        "is_active INTEGER NOT NULL DEFAULT 1" +
                        ")";

        db.execSQL(CREATE_DOCTORS_TABLE);

        // APPOINTMENTS TABLE
        String CREATE_APPOINTMENTS_TABLE =
                "CREATE TABLE IF NOT EXISTS appointments (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "user_id INTEGER NOT NULL, " +
                        "doctor_id INTEGER NOT NULL, " +
                        "appointment_date TEXT NOT NULL, " +
                        "appointment_time TEXT NOT NULL, " +
                        "reason TEXT, " +
                        "status TEXT NOT NULL DEFAULT 'Scheduled' " +
                        "CHECK(status IN ('Scheduled', 'Completed', 'Cancelled')), " +
                        "created_at TEXT DEFAULT CURRENT_TIMESTAMP, " +
                        "FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE, " +
                        "FOREIGN KEY(doctor_id) REFERENCES doctors(id)" +
                        ")";

        db.execSQL(CREATE_APPOINTMENTS_TABLE);

        // DOCTOR REVIEWS TABLE
        String CREATE_DOCTOR_REVIEWS_TABLE =
                "CREATE TABLE IF NOT EXISTS doctor_reviews (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "appointment_id INTEGER NOT NULL UNIQUE, " +
                        "rating INTEGER NOT NULL CHECK(rating BETWEEN 1 AND 5), " +
                        "comment TEXT, " +
                        "created_at TEXT DEFAULT CURRENT_TIMESTAMP, " +
                        "FOREIGN KEY(appointment_id) REFERENCES " +
                        "appointments(id) ON DELETE CASCADE" +
                        ")";

        db.execSQL(CREATE_DOCTOR_REVIEWS_TABLE);

        // Indexes to improve database searches
        db.execSQL(
                "CREATE INDEX IF NOT EXISTS idx_doctors_specialty " +
                        "ON doctors(specialty)"
        );

        db.execSQL(
                "CREATE INDEX IF NOT EXISTS idx_appointments_user " +
                        "ON appointments(user_id, appointment_date)"
        );

        db.execSQL(
                "CREATE INDEX IF NOT EXISTS idx_appointments_doctor " +
                        "ON appointments(doctor_id, appointment_date)"
        );
    }

    // Create doctor availability table
    private void createDoctorAvailabilityTable(SQLiteDatabase db) {

        String CREATE_AVAILABILITY_TABLE =
                "CREATE TABLE IF NOT EXISTS doctor_availability (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "doctor_id INTEGER NOT NULL, " +
                        "available_date TEXT NOT NULL, " +
                        "start_time TEXT NOT NULL, " +
                        "is_available INTEGER NOT NULL DEFAULT 1, " +
                        "FOREIGN KEY(doctor_id) REFERENCES doctors(id) " +
                        "ON DELETE CASCADE, " +
                        "UNIQUE(doctor_id, available_date, start_time)" +
                        ")";

        db.execSQL(CREATE_AVAILABILITY_TABLE);

        db.execSQL(
                "CREATE INDEX IF NOT EXISTS idx_availability_date " +
                        "ON doctor_availability(doctor_id, available_date, is_available)"
        );
    }

    // Insert fictional doctors for testing

    public void insertSampleDoctorsIfEmpty() {

        SQLiteDatabase db = this.getWritableDatabase();

        db.beginTransaction();

        try {

            // Les 6 médecins existants

            insertSampleDoctor(db,
                    "Ahmed", "Ben Ali", "Cardiologist",
                    "CarePlus Demo Clinic 1", "Tunis (demo location)",
                    "00000000", 36.8065, 10.1815);

            insertSampleDoctor(db,
                    "Salma", "Trabelsi", "Dermatologist",
                    "CarePlus Demo Clinic 2", "Tunis (demo location)",
                    "00000000", 36.8125, 10.1750);

            insertSampleDoctor(db,
                    "Youssef", "Karim", "Cardiologist",
                    "CarePlus Demo Clinic 3", "Tunis (demo location)",
                    "00000000", 36.8200, 10.1700);

            insertSampleDoctor(db,
                    "Mariem", "Haddad", "Dentist",
                    "CarePlus Demo Clinic 4", "Tunis (demo location)",
                    "00000000", 36.8380, 10.1850);

            insertSampleDoctor(db,
                    "Sami", "Mansour", "General Practitioner",
                    "CarePlus Demo Clinic 5", "Tunis (demo location)",
                    "00000000", 36.8625, 10.1956);

            insertSampleDoctor(db,
                    "Nour", "Khelifi", "Ophthalmologist",
                    "CarePlus Demo Clinic 6", "Tunis (demo location)",
                    "00000000", 36.8000, 10.1650);


            // Les 6 nouveaux médecins

            insertSampleDoctor(db,
                    "Leila", "Gharbi", "Cardiologist",
                    "CarePlus Demo Clinic 7", "Tunis (demo location)",
                    "00000000", 36.8150, 10.1900);

            insertSampleDoctor(db,
                    "Karim", "Jaziri", "Dermatologist",
                    "CarePlus Demo Clinic 8", "Tunis (demo location)",
                    "00000000", 36.8250, 10.1600);

            insertSampleDoctor(db,
                    "Ines", "Ben Salem", "Dentist",
                    "CarePlus Demo Clinic 9", "Tunis (demo location)",
                    "00000000", 36.8300, 10.1800);

            insertSampleDoctor(db,
                    "Omar", "Chaabane", "General Practitioner",
                    "CarePlus Demo Clinic 10", "Tunis (demo location)",
                    "00000000", 36.8050, 10.2000);

            insertSampleDoctor(db,
                    "Rania", "Mejri", "Ophthalmologist",
                    "CarePlus Demo Clinic 11", "Tunis (demo location)",
                    "00000000", 36.8450, 10.1700);

            insertSampleDoctor(db,
                    "Hichem", "Saidi", "Cardiologist",
                    "CarePlus Demo Clinic 12", "Tunis (demo location)",
                    "00000000", 36.7900, 10.1800);

            db.setTransactionSuccessful();

        } finally {
            db.endTransaction();
        }

        insertSampleAvailabilityIfEmpty();
    }


    // Insert one doctor

    private void insertSampleDoctor(
            SQLiteDatabase db,
            String firstName,
            String lastName,
            String specialty,
            String clinicName,
            String address,
            String phone,
            double latitude,
            double longitude) {

        // Vérifier si le médecin existe déjà
        Cursor cursor = db.query(
                "doctors",
                new String[]{"id"},
                "first_name = ? AND last_name = ?",
                new String[]{firstName, lastName},
                null,
                null,
                null
        );

        boolean exists = cursor.moveToFirst();
        cursor.close();

        // Ne pas ajouter le médecin s'il existe déjà
        if (exists) {
            return;
        }

        ContentValues values = new ContentValues();

        values.put("first_name", firstName);
        values.put("last_name", lastName);
        values.put("specialty", specialty);
        values.put("clinic_name", clinicName);
        values.put("address", address);
        values.put("phone", phone);
        values.put("latitude", latitude);
        values.put("longitude", longitude);
        values.put("is_active", 1);

        long result = db.insert("doctors", null, values);

        if (result == -1) {
            throw new IllegalStateException(
                    "Unable to insert sample doctor"
            );
        }
    }


    // Insert fictional availability for demonstration
    public void insertSampleAvailabilityIfEmpty() {

        SQLiteDatabase db = this.getWritableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT COUNT(*) FROM doctor_availability",
                null
        );

        int count = 0;

        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }

        cursor.close();

        if (count > 0) {
            return;
        }

        db.beginTransaction();

        try {

            Cursor doctorsCursor = db.rawQuery(
                    "SELECT id FROM doctors WHERE is_active = 1",
                    null
            );

            // Generate five future dates for each demo doctor
            int[] dayOffsets = {2, 4, 7, 9, 12};

            String[] timeSlots = {
                    "09:00",
                    "10:00",
                    "11:00",
                    "14:00",
                    "15:00"
            };

            SimpleDateFormat dateFormat =
                    new SimpleDateFormat("yyyy-MM-dd", Locale.US);

            Calendar calendar = Calendar.getInstance();

            if (doctorsCursor.moveToFirst()) {

                do {

                    int doctorId = doctorsCursor.getInt(0);

                    for (int dayOffset : dayOffsets) {

                        calendar = Calendar.getInstance();
                        calendar.add(Calendar.DAY_OF_YEAR, dayOffset);

                        String date = dateFormat.format(
                                calendar.getTime()
                        );

                        for (String time : timeSlots) {

                            ContentValues values = new ContentValues();

                            values.put("doctor_id", doctorId);
                            values.put("available_date", date);
                            values.put("start_time", time);
                            values.put("is_available", 1);

                            db.insert(
                                    "doctor_availability",
                                    null,
                                    values
                            );
                        }
                    }

                } while (doctorsCursor.moveToNext());
            }

            doctorsCursor.close();

            db.setTransactionSuccessful();

        } finally {
            db.endTransaction();
        }
    }

    public ArrayList<String> getAllSpecialties() {

        ArrayList<String> specialties = new ArrayList<>();

        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT DISTINCT specialty FROM doctors " +
                        "WHERE is_active = 1 " +
                        "ORDER BY specialty COLLATE NOCASE",
                null
        );

        if (cursor.moveToFirst()) {
            do {
                String specialty = cursor.getString(
                        cursor.getColumnIndexOrThrow("specialty")
                );

                specialties.add(specialty);

            } while (cursor.moveToNext());
        }

        cursor.close();

        return specialties;
    }

    public ArrayList<Doctor> getDoctorsBySpecialty(String specialty) {

        ArrayList<Doctor> doctors = new ArrayList<>();

        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT id, first_name, last_name, specialty, " +
                        "clinic_name, address, phone, latitude, " +
                        "longitude, photo_url " +
                        "FROM doctors " +
                        "WHERE specialty = ? AND is_active = 1",
                new String[]{specialty}
        );

        if (cursor.moveToFirst()) {
            do {
                int id = cursor.getInt(
                        cursor.getColumnIndexOrThrow("id")
                );

                String firstName = cursor.getString(
                        cursor.getColumnIndexOrThrow("first_name")
                );

                String lastName = cursor.getString(
                        cursor.getColumnIndexOrThrow("last_name")
                );

                String doctorSpecialty = cursor.getString(
                        cursor.getColumnIndexOrThrow("specialty")
                );

                String clinicName = cursor.getString(
                        cursor.getColumnIndexOrThrow("clinic_name")
                );

                String address = cursor.getString(
                        cursor.getColumnIndexOrThrow("address")
                );

                String phone = cursor.getString(
                        cursor.getColumnIndexOrThrow("phone")
                );

                double latitude = cursor.getDouble(
                        cursor.getColumnIndexOrThrow("latitude")
                );

                double longitude = cursor.getDouble(
                        cursor.getColumnIndexOrThrow("longitude")
                );

                String photoUrl = cursor.getString(
                        cursor.getColumnIndexOrThrow("photo_url")
                );

                Doctor doctor = new Doctor(
                        id,
                        firstName,
                        lastName,
                        doctorSpecialty,
                        clinicName,
                        address,
                        phone,
                        latitude,
                        longitude,
                        photoUrl
                );

                doctors.add(doctor);

            } while (cursor.moveToNext());
        }

        cursor.close();

        return doctors;
    }

    // Get the average rating and number of reviews for a doctor
    public double[] getDoctorRatingSummary(int doctorId) {

        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT AVG(r.rating) AS average_rating, " +
                        "COUNT(r.id) AS review_count " +
                        "FROM doctor_reviews r " +
                        "INNER JOIN appointments a " +
                        "ON r.appointment_id = a.id " +
                        "WHERE a.doctor_id = ? AND a.status = 'Completed'",
                new String[]{String.valueOf(doctorId)}
        );

        double averageRating = 0;
        int reviewCount = 0;

        if (cursor.moveToFirst()) {
            averageRating = cursor.getDouble(0);
            reviewCount = cursor.getInt(1);
        }

        cursor.close();

        return new double[]{averageRating, reviewCount};
    }

    // Get available dates for a doctor
    public ArrayList<String> getAvailableDates(int doctorId) {

        ArrayList<String> dates = new ArrayList<>();

        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT DISTINCT available_date " +
                        "FROM doctor_availability " +
                        "WHERE doctor_id = ? " +
                        "AND is_available = 1 " +
                        "AND available_date >= date('now', 'localtime') " +
                        "ORDER BY available_date ASC",
                new String[]{String.valueOf(doctorId)}
        );

        if (cursor.moveToFirst()) {
            do {
                dates.add(cursor.getString(0));
            } while (cursor.moveToNext());
        }

        cursor.close();

        return dates;
    }

    // Get available time slots for a doctor on a selected date
    public ArrayList<String> getAvailableTimeSlots(
            int doctorId, String selectedDate) {

        ArrayList<String> times = new ArrayList<>();

        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT start_time FROM doctor_availability " +
                        "WHERE doctor_id = ? " +
                        "AND available_date = ? " +
                        "AND is_available = 1 " +
                        "AND (available_date > date('now', 'localtime') " +
                        "OR start_time > time('now', 'localtime')) " +
                        "ORDER BY start_time ASC",
                new String[]{
                        String.valueOf(doctorId),
                        selectedDate
                }
        );

        if (cursor.moveToFirst()) {
            do {
                times.add(cursor.getString(0));
            } while (cursor.moveToNext());
        }

        cursor.close();

        return times;
    }

    // Book an appointment using an available time slot
    public long bookAppointment(
            long userId,
            int doctorId,
            String appointmentDate,
            String appointmentTime,
            String reason) {

        if (userId <= 0 || doctorId <= 0 ||
                appointmentDate == null || appointmentTime == null) {
            return -1;
        }

        SQLiteDatabase db = this.getWritableDatabase();

        long appointmentId = -1;

        db.beginTransaction();

        try {

            // Reserve the slot only if it is still available
            ContentValues slotValues = new ContentValues();
            slotValues.put("is_available", 0);

            int updatedRows = db.update(
                    "doctor_availability",
                    slotValues,
                    "doctor_id = ? AND available_date = ? " +
                            "AND start_time = ? AND is_available = 1 " +
                            "AND (available_date > date('now', 'localtime') " +
                            "OR (available_date = date('now', 'localtime') " +
                            "AND start_time > time('now', 'localtime')))",
                    new String[]{
                            String.valueOf(doctorId),
                            appointmentDate,
                            appointmentTime
                    }
            );

            // Slot is no longer available or does not exist
            if (updatedRows != 1) {
                return -1;
            }

            // Prepare appointment information
            ContentValues appointmentValues = new ContentValues();

            appointmentValues.put("user_id", userId);
            appointmentValues.put("doctor_id", doctorId);
            appointmentValues.put("appointment_date", appointmentDate);
            appointmentValues.put("appointment_time", appointmentTime);
            appointmentValues.put("reason", reason);
            appointmentValues.put("status", "Scheduled");

            // Insert appointment
            appointmentId = db.insert(
                    "appointments",
                    null,
                    appointmentValues
            );

            if (appointmentId == -1) {
                return -1;
            }

            db.setTransactionSuccessful();

        } finally {
            db.endTransaction();
        }

        return appointmentId;
    }

    // Cancel an appointment and release its reserved slot
    public boolean cancelAppointment(long appointmentId, long userId) {

        if (appointmentId <= 0 || userId <= 0) {
            return false;
        }

        SQLiteDatabase db = this.getWritableDatabase();

        boolean success = false;

        db.beginTransaction();

        try {

            Cursor cursor = db.rawQuery(
                    "SELECT doctor_id, appointment_date, appointment_time " +
                            "FROM appointments " +
                            "WHERE id = ? AND user_id = ? " +
                            "AND status = 'Scheduled'",
                    new String[]{
                            String.valueOf(appointmentId),
                            String.valueOf(userId)
                    }
            );

            if (!cursor.moveToFirst()) {
                cursor.close();
                return false;
            }

            int doctorId = cursor.getInt(0);
            String date = cursor.getString(1);
            String time = cursor.getString(2);

            cursor.close();

            ContentValues appointmentValues = new ContentValues();
            appointmentValues.put("status", "Cancelled");

            int updated = db.update(
                    "appointments",
                    appointmentValues,
                    "id = ? AND user_id = ? AND status = 'Scheduled'",
                    new String[]{
                            String.valueOf(appointmentId),
                            String.valueOf(userId)
                    }
            );

            if (updated != 1) {
                return false;
            }

            // Release the reserved slot
            ContentValues slotValues = new ContentValues();
            slotValues.put("is_available", 1);

            db.update(
                    "doctor_availability",
                    slotValues,
                    "doctor_id = ? AND available_date = ? " +
                            "AND start_time = ?",
                    new String[]{
                            String.valueOf(doctorId),
                            date,
                            time
                    }
            );

            db.setTransactionSuccessful();
            success = true;

        } finally {
            db.endTransaction();
        }

        return success;
    }

    // Mark past scheduled appointments as completed
    public void markPastAppointmentsCompleted(long userId) {

        if (userId <= 0) {
            return;
        }

        SQLiteDatabase db = this.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("status", "Completed");

        db.update(
                "appointments",
                values,
                "user_id = ? AND status = 'Scheduled' AND (" +
                        "appointment_date < date('now', 'localtime') OR " +
                        "(appointment_date = date('now', 'localtime') " +
                        "AND appointment_time <= time('now', 'localtime'))" +
                        ")",
                new String[]{String.valueOf(userId)}
        );
    }


    // Get all appointments belonging to a user
    public Cursor getUserAppointments(long userId) {

        SQLiteDatabase db = this.getReadableDatabase();

        return db.rawQuery(
                "SELECT " +
                        "a.id AS appointment_id, " +
                        "a.doctor_id, " +
                        "a.appointment_date, " +
                        "a.appointment_time, " +
                        "a.reason, " +
                        "a.status, " +
                        "d.first_name, " +
                        "d.last_name, " +
                        "d.specialty, " +
                        "CASE WHEN r.id IS NULL THEN 0 ELSE 1 END " +
                        "AS has_review " +
                        "FROM appointments a " +
                        "INNER JOIN doctors d ON d.id = a.doctor_id " +
                        "LEFT JOIN doctor_reviews r " +
                        "ON r.appointment_id = a.id " +
                        "WHERE a.user_id = ? " +
                        "ORDER BY " +
                        "CASE WHEN a.status = 'Scheduled' THEN 0 ELSE 1 END, " +
                        "CASE WHEN a.status = 'Scheduled' " +
                        "THEN a.appointment_date END ASC, " +
                        "CASE WHEN a.status = 'Scheduled' " +
                        "THEN a.appointment_time END ASC, " +
                        "a.appointment_date DESC, " +
                        "a.appointment_time DESC",
                new String[]{String.valueOf(userId)}
        );
    }


    // Save a review for a completed appointment
    public boolean saveDoctorReview(
            long appointmentId,
            long userId,
            int rating,
            String comment) {

        if (appointmentId <= 0 ||
                userId <= 0 ||
                rating < 1 ||
                rating > 5) {

            return false;
        }

        SQLiteDatabase db = this.getWritableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT id FROM appointments " +
                        "WHERE id = ? AND user_id = ? " +
                        "AND status = 'Completed'",
                new String[]{
                        String.valueOf(appointmentId),
                        String.valueOf(userId)
                }
        );

        boolean appointmentCompleted =
                cursor.moveToFirst();

        cursor.close();

        if (!appointmentCompleted) {
            return false;
        }

        ContentValues values = new ContentValues();

        values.put("appointment_id", appointmentId);
        values.put("rating", rating);

        if (comment == null || comment.trim().isEmpty()) {
            values.putNull("comment");
        } else {
            values.put("comment", comment.trim());
        }

        long result = db.insert(
                "doctor_reviews",
                null,
                values
        );

        return result != -1;
    }

}
