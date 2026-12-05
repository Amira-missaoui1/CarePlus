
package com.example.careplus;

public class Doctor {

    private int id;
    private String firstName;
    private String lastName;
    private String specialty;
    private String clinicName;
    private String address;
    private String phone;
    private double latitude;
    private double longitude;
    private String photoUrl;
    private double distance;

    public Doctor(int id, String firstName, String lastName,
                  String specialty, String clinicName,
                  String address, String phone,
                  double latitude, double longitude,
                  String photoUrl) {

        this.id = id;
        this.firstName = firstName;
        this.lastName = lastName;
        this.specialty = specialty;
        this.clinicName = clinicName;
        this.address = address;
        this.phone = phone;
        this.latitude = latitude;
        this.longitude = longitude;
        this.photoUrl = photoUrl;
        this.distance = -1;
    }

    public int getId() {
        return id;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getFullName() {
        return firstName + " " + lastName;
    }

    public String getSpecialty() {
        return specialty;
    }

    public String getClinicName() {
        return clinicName;
    }

    public String getAddress() {
        return address;
    }

    public String getPhone() {
        return phone;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public String getPhotoUrl() {
        return photoUrl;
    }

    public double getDistance() {
        return distance;
    }

    public void setDistance(double distance) {
        this.distance = distance;
    }
}
