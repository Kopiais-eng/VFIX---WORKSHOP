package com.example.workshopapp;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import com.bumptech.glide.Glide;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ServiceRequestDetailActivity extends AppCompatActivity {

    private TextView tvStatus, tvDate, tvTravellerName, tvBrand, tvPlate, tvTopic, tvDesc, tvTotal, tvPaymentMethod;
    private ImageView ivServiceProof;
    private View cardServiceProof;
    private LinearLayout llBillContainer;
    private ServiceRequest request;
    private LinearLayout llBillItemsContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_service_request_detail);

        initViews();

        request = (ServiceRequest) getIntent().getSerializableExtra("service_request");
        if (request != null) {
            bindData();
        }
    }

    private void initViews() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());


        tvStatus = findViewById(R.id.tvDetailStatus);
        tvDate = findViewById(R.id.tvDetailDate);
        tvTravellerName = findViewById(R.id.tvDetailTravellerName);
        tvBrand = findViewById(R.id.tvDetailVehicleBrand);
        tvPlate = findViewById(R.id.tvDetailPlateNo);
        tvTopic = findViewById(R.id.tvDetailTopic);
        tvDesc = findViewById(R.id.tvDetailDesc);
        tvTotal = findViewById(R.id.tvDetailTotal);
        tvPaymentMethod = findViewById(R.id.tvDetailPaymentMethod);
        ivServiceProof = findViewById(R.id.ivServiceProof);
        cardServiceProof = findViewById(R.id.cardServiceProof);
        llBillItemsContainer = findViewById(R.id.llBillItemsContainer);
    }

    private void bindData() {
        tvStatus.setText(request.getStatus().toUpperCase());

        // Change color based on status
        if ("paid".equals(request.getStatus()) || "completed".equals(request.getStatus())) {
            tvStatus.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
        } else if ("declined".equals(request.getStatus())) {
            tvStatus.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
        }

        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault());
        tvDate.setText("Date: " + sdf.format(new Date(request.getTimestamp())));

        tvTravellerName.setText(request.getTravellerName());
        tvBrand.setText(request.getVehicleBrand() != null ? request.getVehicleBrand() : "--");
        tvPlate.setText(request.getPlateNo() != null ? request.getPlateNo() : "--");
        tvTopic.setText(request.getTopic());
        tvDesc.setText(request.getDescription());

        // LOAD EVERYTHING FROM COMPLETION DETAILS
        if (request.getCompletionDetails() != null) {
            Map<String, Object> details = (Map<String, Object>) request.getCompletionDetails();

            // 1. Load Proof Image
            String proofUrl = (String) details.get("serviceImageUrl");
            if (proofUrl != null && !proofUrl.isEmpty()) {
                cardServiceProof.setVisibility(View.VISIBLE);
                Glide.with(this).load(proofUrl).into(ivServiceProof);
            }

            // 2. Load Payment Method
            String method = (String) details.get("paymentMethod");
            tvPaymentMethod.setText(method != null ? method : "Cash");

            // 3. Load Total Price
            String totalVal = "0.00";
            if (details.containsKey("totalPrice")) {
                totalVal = String.valueOf(details.get("totalPrice"));
            } else if (details.containsKey("total")) {
                totalVal = String.valueOf(details.get("total"));
            }
            tvTotal.setText("RM " + totalVal);

            // 4. Load Spare Parts List
            // Inside bindData() in ServiceRequestDetailActivity.java
            List<Map<String, Object>> items = (List<Map<String, Object>>) details.get("items");
            if (items != null) {
                llBillItemsContainer.removeAllViews(); // ONLY clears the items, not the total label
                for (Map<String, Object> item : items) {
                    String name = item.containsKey("name") ? String.valueOf(item.get("name")) : String.valueOf(item.get("itemName"));
                    String price = String.valueOf(item.get("price"));
                    String qty = item.containsKey("quantity") ? String.valueOf(item.get("quantity")) : "1";

                    if (name != null && !name.equals("null") && !name.isEmpty()) {
                        addBillRow(name, qty, price);
                    }
                }
            }
        }
    }

    private void addBillRow(String name, String qty, String price) {
        // This assumes you have item_receipt_row.xml from our previous conversation
        View row = getLayoutInflater().inflate(R.layout.item_receipt_row, null);
        TextView nameTxt = row.findViewById(R.id.tvReceiptItemName);
        TextView qtyTxt = row.findViewById(R.id.tvReceiptItemQty);
        TextView priceTxt = row.findViewById(R.id.tvReceiptItemPrice);
        nameTxt.setText(name);
        qtyTxt.setText(qty);
        priceTxt.setText("RM " + price);
        llBillItemsContainer.addView(row, 0);// Adds items above the total
    }
}