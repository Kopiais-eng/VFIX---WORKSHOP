package com.example.workshopapp;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class CompletionFormActivity extends AppCompatActivity {

    private ImageView ivWorkResult;
    private LinearLayout itemsContainer;
    private TextView tvTotalPrice;
    private TextInputEditText etNotes;
    private ProgressBar pbLoading;
    private ServiceRequest serviceRequest;
    
    private Uri imageUri;
    private DatabaseReference mDatabase;
    private FirebaseStorage mStorage;
    private double totalAmount = 0.0;

    private final ActivityResultLauncher<Intent> imagePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    imageUri = result.getData().getData();
                    ivWorkResult.setImageURI(imageUri);
                    ivWorkResult.setColorFilter(0);
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_completion_form);

        mDatabase = FirebaseDatabase.getInstance().getReference();
        mStorage = FirebaseStorage.getInstance();

        serviceRequest = (ServiceRequest) getIntent().getSerializableExtra("service_request");
        if (serviceRequest == null) {
            Toast.makeText(this, "Error: Request data missing", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        ivWorkResult = findViewById(R.id.ivWorkResult);
        itemsContainer = findViewById(R.id.itemsContainer);
        tvTotalPrice = findViewById(R.id.tvTotalPrice);
        etNotes = findViewById(R.id.etNotes);
        pbLoading = findViewById(R.id.pbLoading);

        ivWorkResult.setOnClickListener(v -> openImagePicker());
        findViewById(R.id.btnBackForm).setOnClickListener(v -> finish());
        findViewById(R.id.btnAddItem).setOnClickListener(v -> addSparePartItem());
        findViewById(R.id.btnSubmitCompletion).setOnClickListener(v -> validateAndSubmit());

        // Add one default item
        addSparePartItem();
    }

    private void addSparePartItem() {
        View itemView = LayoutInflater.from(this).inflate(R.layout.item_spare_part, itemsContainer, false);
        
        TextInputEditText etItemName = itemView.findViewById(R.id.etItemName);
        TextInputEditText etItemPrice = itemView.findViewById(R.id.etItemPrice);
        TextView tvQty = itemView.findViewById(R.id.tvQty);
        MaterialButton btnPlus = itemView.findViewById(R.id.btnPlus);
        MaterialButton btnMinus = itemView.findViewById(R.id.btnMinus);
        View btnRemove = itemView.findViewById(R.id.btnRemoveItem);

        btnPlus.setOnClickListener(v -> {
            int qty = Integer.parseInt(tvQty.getText().toString());
            qty++;
            tvQty.setText(String.valueOf(qty));
            calculateTotal();
        });

        btnMinus.setOnClickListener(v -> {
            int qty = Integer.parseInt(tvQty.getText().toString());
            if (qty > 1) {
                qty--;
                tvQty.setText(String.valueOf(qty));
                calculateTotal();
            }
        });

        btnRemove.setOnClickListener(v -> {
            if (itemsContainer.getChildCount() > 1) {
                itemsContainer.removeView(itemView);
                calculateTotal();
            } else {
                Toast.makeText(this, "At least one item is required", Toast.LENGTH_SHORT).show();
            }
        });

        etItemPrice.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                calculateTotal();
            }
        });

        itemsContainer.addView(itemView);
    }

    private void calculateTotal() {
        totalAmount = 0.0;
        for (int i = 0; i < itemsContainer.getChildCount(); i++) {
            View itemView = itemsContainer.getChildAt(i);
            TextInputEditText etItemPrice = itemView.findViewById(R.id.etItemPrice);
            TextView tvQty = itemView.findViewById(R.id.tvQty);

            String priceStr = etItemPrice.getText().toString();
            int qty = Integer.parseInt(tvQty.getText().toString());

            if (!priceStr.isEmpty()) {
                try {
                    double price = Double.parseDouble(priceStr);
                    totalAmount += (price * qty);
                } catch (NumberFormatException ignored) {}
            }
        }
        tvTotalPrice.setText(String.format(Locale.getDefault(), "RM %.2f", totalAmount));
    }

    private void openImagePicker() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        imagePickerLauncher.launch(intent);
    }

    private void validateAndSubmit() {
        if (imageUri == null) {
            Toast.makeText(this, "Please select a work result picture", Toast.LENGTH_SHORT).show();
            return;
        }

        List<Map<String, Object>> itemsList = new ArrayList<>();
        for (int i = 0; i < itemsContainer.getChildCount(); i++) {
            View itemView = itemsContainer.getChildAt(i);
            TextInputEditText etItemName = itemView.findViewById(R.id.etItemName);
            TextInputEditText etItemPrice = itemView.findViewById(R.id.etItemPrice);
            TextView tvQty = itemView.findViewById(R.id.tvQty);

            String name = etItemName.getText().toString().trim();
            String priceStr = etItemPrice.getText().toString().trim();
            int qty = Integer.parseInt(tvQty.getText().toString());

            if (name.isEmpty() || priceStr.isEmpty()) {
                Toast.makeText(this, "Please fill in all item details", Toast.LENGTH_SHORT).show();
                return;
            }

            Map<String, Object> item = new HashMap<>();
            item.put("name", name);
            item.put("price", Double.parseDouble(priceStr));
            item.put("quantity", qty);
            itemsList.add(item);
        }

        uploadData(itemsList);
    }

    private void uploadData(List<Map<String, Object>> itemsList) {
        pbLoading.setVisibility(View.VISIBLE);
        findViewById(R.id.btnSubmitCompletion).setEnabled(false);

        StorageReference storageRef = mStorage.getReference().child("completion_images/" + serviceRequest.getRequestId() + ".jpg");
        storageRef.putFile(imageUri).addOnSuccessListener(taskSnapshot -> {
            storageRef.getDownloadUrl().addOnSuccessListener(uri -> {
                saveCompletionToDatabase(itemsList, uri.toString());
            });
        }).addOnFailureListener(e -> {
            pbLoading.setVisibility(View.GONE);
            findViewById(R.id.btnSubmitCompletion).setEnabled(true);
            Toast.makeText(this, "Image Upload Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        });
    }

    private void saveCompletionToDatabase(List<Map<String, Object>> itemsList, String imageUrl) {
        String requestId = serviceRequest.getRequestId();
        String notes = etNotes.getText().toString().trim();

        Map<String, Object> completionData = new HashMap<>();
        completionData.put("items", itemsList);
        completionData.put("totalPrice", totalAmount);
        completionData.put("notes", notes);
        completionData.put("serviceImageUrl", imageUrl);
        completionData.put("completionTimestamp", System.currentTimeMillis());

        Map<String, Object> updates = new HashMap<>();
        // This status change triggers the "Resume" button in the workshop list
        updates.put("status", "completed");
        updates.put("completionDetails", completionData);

        pbLoading.setVisibility(View.VISIBLE);
        mDatabase.child("ServiceRequests").child(requestId).updateChildren(updates)
                .addOnSuccessListener(aVoid -> {
                    pbLoading.setVisibility(View.GONE);

                    // UPDATE local object so the next screen shows correct data
                    serviceRequest.setStatus("completed");
                    serviceRequest.setCompletionDetails(completionData);

                    Toast.makeText(this, "Bill Summary Created!", Toast.LENGTH_SHORT).show();

                    Intent intent = new Intent(this, ReceiptSummaryActivity.class);
                    intent.putExtra("service_request", serviceRequest);
                    startActivity(intent);
                    finish();
                })
                .addOnFailureListener(e -> {
                    pbLoading.setVisibility(View.GONE);
                    findViewById(R.id.btnSubmitCompletion).setEnabled(true);
                    Toast.makeText(this, "Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}