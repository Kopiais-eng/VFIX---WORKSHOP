package com.example.workshopapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.android.material.button.MaterialButtonToggleGroup;


import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ReceiptSummaryActivity extends AppCompatActivity {

    private TextView tvCustomerName, tvDate, tvTotal, tvVehicleBrand, tvPlateNo;
    private CardView cardQrPreview;
    private ImageView ivReceiptQR;
    private String workshopQrUrl = "";
    private LinearLayout itemsContainer;
    private ServiceRequest serviceRequest;
    private DatabaseReference mDatabase;
    private MaterialButtonToggleGroup togglePaymentMethod;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_receipt_summary);

        mDatabase = FirebaseDatabase.getInstance().getReference();
        serviceRequest = (ServiceRequest) getIntent().getSerializableExtra("service_request");

        if (serviceRequest == null) {
            Toast.makeText(this, "Error: Data lost", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        tvCustomerName = findViewById(R.id.tvReceiptCustomerName);
        tvDate = findViewById(R.id.tvReceiptDate);
        tvTotal = findViewById(R.id.tvReceiptTotal);
        tvVehicleBrand = findViewById(R.id.tvReceiptVehicleBrand);
        tvPlateNo = findViewById(R.id.tvReceiptPlateNo);
        itemsContainer = findViewById(R.id.receiptItemsContainer);
        togglePaymentMethod = findViewById(R.id.togglePaymentMethod);


        displayReceiptDetails();

        findViewById(R.id.btnPaymentComplete).setOnClickListener(v -> markAsPaid());

        cardQrPreview = findViewById(R.id.cardQrPreview);
        ivReceiptQR = findViewById(R.id.ivReceiptQR);

// Listener to show/hide QR code based on selection
        togglePaymentMethod.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                if (checkedId == R.id.btnQR) {
                    cardQrPreview.setVisibility(View.VISIBLE);
                    loadWorkshopQrCode(); // Fetch image if QR is selected
                } else {
                    cardQrPreview.setVisibility(View.GONE);
                }
            }
        });
    }

    private void displayReceiptDetails() {
        tvCustomerName.setText("Customer: " + serviceRequest.getTravellerName());
        tvVehicleBrand.setText("Brand: " + (serviceRequest.getVehicleBrand() != null ? serviceRequest.getVehicleBrand() : "--"));
        tvPlateNo.setText("Plate: " + (serviceRequest.getPlateNo() != null ? serviceRequest.getPlateNo() : "--"));
        
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault());
        tvDate.setText("Date: " + sdf.format(new Date()));

        // Fetch the details we just saved in the previous step
        mDatabase.child("ServiceRequests").child(serviceRequest.getRequestId())
                .child("completionDetails").get().addOnSuccessListener(snapshot -> {
                    if (snapshot.exists()) {
                        Double total = snapshot.child("totalPrice").getValue(Double.class);
                        tvTotal.setText(String.format(Locale.getDefault(), "RM %.2f", total != null ? total : 0.0));

                        itemsContainer.removeAllViews();
                        DataSnapshot itemsSnap = snapshot.child("items");
                        for (DataSnapshot itemSnap : itemsSnap.getChildren()) {
                            String name = itemSnap.child("itemName").getValue(String.class);
                            Double price = itemSnap.child("price").getValue(Double.class);
                            Long qty = itemSnap.child("quantity").getValue(Long.class);

                            addItemToReceipt(name, qty != null ? qty.intValue() : 1, price != null ? price : 0.0);
                        }
                    }
                }).addOnFailureListener(e -> Toast.makeText(this, "Failed to load receipt", Toast.LENGTH_SHORT).show());
    }

    private void addItemToReceipt(String name, int qty, double price) {
        View row = LayoutInflater.from(this).inflate(R.layout.item_receipt_row, itemsContainer, false);
        ((TextView) row.findViewById(R.id.tvReceiptItemName)).setText(name);
        ((TextView) row.findViewById(R.id.tvReceiptItemQty)).setText(String.valueOf(qty));
        ((TextView) row.findViewById(R.id.tvReceiptItemPrice)).setText(String.format(Locale.getDefault(), "RM %.2f", price * qty));
        itemsContainer.addView(row);
    }

    private void markAsPaid() {
        // 1. Get the selected payment method from the toggle group
        int checkedId = togglePaymentMethod.getCheckedButtonId();
        String paymentMethod = (checkedId == R.id.btnCash) ? "Cash" : "QR Code";

        String requestId = serviceRequest.getRequestId();

        // 2. Prepare multiple updates (Status and Payment Method)
        java.util.HashMap<String, Object> updates = new java.util.HashMap<>();
        updates.put("status", "paid");
        updates.put("completionDetails/paymentMethod", paymentMethod);

        // 3. Update Firebase using updateChildren to save both at once
        mDatabase.child("ServiceRequests").child(requestId).updateChildren(updates)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Payment Confirmed via " + paymentMethod + ". Job Closed.", Toast.LENGTH_LONG).show();

                    // Return to workshop main screen
                    Intent intent = new Intent(this, workshop.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    startActivity(intent);
                    finish();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error saving payment: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
    private void loadWorkshopQrCode() {
        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        DatabaseReference workshopRef = FirebaseDatabase.getInstance()
                .getReference("workshops").child(uid);

        workshopRef.child("qrImageUrl").get().addOnCompleteListener(task -> {
            if (task.isSuccessful() && task.getResult().getValue() != null) {
                workshopQrUrl = task.getResult().getValue(String.class);

                if (!workshopQrUrl.isEmpty()) {
                    Glide.with(this)
                            .load(workshopQrUrl)
                            .placeholder(R.drawable.avatar)
                            .into(ivReceiptQR);
                }
            } else {
                Toast.makeText(this, "No QR Code found in settings", Toast.LENGTH_SHORT).show();
            }
        });
    }

}