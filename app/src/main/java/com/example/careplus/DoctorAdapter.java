
package com.example.careplus;

import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Locale;

public class DoctorAdapter extends RecyclerView.Adapter<DoctorAdapter.DoctorViewHolder> {

    private final ArrayList<Doctor> doctors;
    private final long userId;

    // Constructor
    public DoctorAdapter(ArrayList<Doctor> doctors, long userId) {
        this.doctors = doctors;
        this.userId = userId;
    }

    @NonNull
    @Override
    public DoctorViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_doctor, parent, false);

        return new DoctorViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DoctorViewHolder holder, int position) {

        Doctor doctor = doctors.get(position);

        // Main information
        holder.tvDoctorName.setText("Dr. " + doctor.getFullName());
        holder.tvDoctorSpecialty.setText(doctor.getSpecialty());
        holder.ivDoctorPhoto.setImageResource(
                getDoctorPhotoResource(doctor)
        );

        // Display doctor distance
        if (doctor.getDistance() >= 0) {

            String distanceText = String.format(
                    Locale.getDefault(),
                    "%.2f km away",
                    doctor.getDistance()
            );

            holder.tvDoctorDistance.setText(distanceText);

        } else {
            holder.tvDoctorDistance.setText("Distance unavailable");
        }

        // Get doctor rating from database
        double[] ratingData =
                new DatabaseHelper(holder.itemView.getContext())
                        .getDoctorRatingSummary(doctor.getId());

        double averageRating = ratingData[0];
        int reviewCount = (int) ratingData[1];

        // Display rating
        if (reviewCount > 0) {

            String ratingText = String.format(
                    Locale.getDefault(),
                    "★ %.1f/5 (%d reviews)",
                    averageRating,
                    reviewCount
            );

            holder.tvDoctorRating.setText(ratingText);

        } else {
            holder.tvDoctorRating.setText("No reviews yet");
        }

        // Additional information
        holder.tvDoctorClinic.setText("Clinic: " + doctor.getClinicName());
        holder.tvDoctorAddress.setText("Address: " + doctor.getAddress());
        holder.tvDoctorPhone.setText("Phone: " + doctor.getPhone());

        // Initially hide the details
        holder.layoutDoctorDetails.setVisibility(View.GONE);
        holder.tvViewDetails.setText("View details  →");

        // Show or hide details
        holder.tvViewDetails.setOnClickListener(v -> {

            if (holder.layoutDoctorDetails.getVisibility() == View.GONE) {

                holder.layoutDoctorDetails.setVisibility(View.VISIBLE);
                holder.tvViewDetails.setText("Hide details  ↑");

            } else {

                holder.layoutDoctorDetails.setVisibility(View.GONE);
                holder.tvViewDetails.setText("View details  →");
            }
        });

        // Choose doctor
        holder.btnChooseDoctor.setOnClickListener(v -> {

            Intent intent = new Intent(
                    holder.itemView.getContext(),
                    BookAppointmentActivity.class
            );

            // Send selected doctor information
            intent.putExtra("DOCTOR_ID", doctor.getId());
            intent.putExtra("DOCTOR_NAME", doctor.getFullName());
            intent.putExtra("DOCTOR_SPECIALTY", doctor.getSpecialty());

            // Send user ID
            intent.putExtra("USER_ID", userId);

            holder.itemView.getContext().startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return doctors.size();
    }

    public static class DoctorViewHolder extends RecyclerView.ViewHolder {

        ImageView ivDoctorPhoto;

        TextView tvDoctorName;
        TextView tvDoctorSpecialty;
        TextView tvDoctorDistance;
        TextView tvDoctorRating;
        TextView tvViewDetails;

        TextView tvDoctorClinic;
        TextView tvDoctorAddress;
        TextView tvDoctorPhone;

        View layoutDoctorDetails;
        Button btnChooseDoctor;

        public DoctorViewHolder(@NonNull View itemView) {
            super(itemView);

            ivDoctorPhoto = itemView.findViewById(R.id.ivDoctorPhoto);

            tvDoctorName = itemView.findViewById(R.id.tvDoctorName);
            tvDoctorSpecialty = itemView.findViewById(R.id.tvDoctorSpecialty);
            tvDoctorDistance = itemView.findViewById(R.id.tvDoctorDistance);
            tvDoctorRating = itemView.findViewById(R.id.tvDoctorRating);
            tvViewDetails = itemView.findViewById(R.id.tvViewDetails);

            tvDoctorClinic = itemView.findViewById(R.id.tvDoctorClinic);
            tvDoctorAddress = itemView.findViewById(R.id.tvDoctorAddress);
            tvDoctorPhone = itemView.findViewById(R.id.tvDoctorPhone);

            layoutDoctorDetails = itemView.findViewById(R.id.layoutDoctorDetails);
            btnChooseDoctor = itemView.findViewById(R.id.btnChooseDoctor);
        }
    }

    private int getDoctorPhotoResource(Doctor doctor) {

        String firstName = doctor.getFirstName();

        if (firstName == null) {
            return R.drawable.ic_doctor_avatar;
        }

        if (firstName.equalsIgnoreCase("Ahmed")) {
            return R.drawable.doctor_ahmed;
        }

        if (firstName.equalsIgnoreCase("Salma")) {
            return R.drawable.doctor_salma;
        }

        if (firstName.equalsIgnoreCase("Youssef")) {
            return R.drawable.doctor_youssef;
        }

        if (firstName.equalsIgnoreCase("Mariem")) {
            return R.drawable.doctor_mariem;
        }

        if (firstName.equalsIgnoreCase("Sami")) {
            return R.drawable.doctor_sami;
        }

        if (firstName.equalsIgnoreCase("Nour")) {
            return R.drawable.doctor_nour;
        }

        return R.drawable.ic_doctor_avatar;
    }

}
