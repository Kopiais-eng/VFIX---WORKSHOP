package com.example.workshopapp;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.gms.common.api.Status;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.storage.UploadTask;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.libraries.places.api.Places;
import com.google.android.libraries.places.api.model.Place;
import com.google.android.libraries.places.widget.AutocompleteSupportFragment;
import com.google.android.libraries.places.widget.listener.PlaceSelectionListener;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class workshop extends AppCompatActivity implements OnMapReadyCallback, 
        WorkshopAdapter.OnWorkshopUpdateListener, 
        ServiceRequestAdapter.OnRequestActionListener {

    private GoogleMap mMap;
    private EditText etName, etPhone;
    private Button btnSave;
    private ProgressBar progressBar;
    private RecyclerView rvRequests, rvHistory, rvWorkshop;
    private MaterialButtonToggleGroup tabToggleGroup, typeToggleGroup;
    private ShapeableImageView ivWorkshopImage;
    private AutocompleteSupportFragment autocompleteFragment;
    
    private WorkshopAdapter workshopAdapter;
    private ServiceRequestAdapter pendingAdapter, historyAdapter;
    private List<ServiceRequest> pendingList = new ArrayList<>();
    private List<ServiceRequest> historyList = new ArrayList<>();

    // Helper variables
    private String selectedAddress = "";
    private LatLng selectedLatLng = null;
    private Uri imageUri = null;
    private String existingImageUrl = "";
    private boolean isManagingImage = false;

    private DatabaseReference mDatabase;
    private FirebaseAuth mAuth;
    private FirebaseStorage mStorage;

    private String existingQrImageUrl = "";
    private boolean isManagingQR = false;

    private final ActivityResultLauncher<Intent> imagePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Uri selectedUri = result.getData().getData();

                    if (isManagingQR) {
                        // CASE 1: This is ONLY for the QR Code
                        uploadQrToFirebase(selectedUri);
                    } else if (isManagingImage) {
                        // CASE 2: This is ONLY for editing the workshop image in the Manage tab
                        imageUri = selectedUri;
                        if (workshopAdapter != null) {
                            workshopAdapter.updateImage(selectedUri.toString());
                        }
                    } else {
                        // CASE 3: This is the original logic for the main profile image
                        imageUri = selectedUri;
                        ivWorkshopImage.setImageURI(selectedUri);
                    }
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_workshop);

        // 1. Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance().getReference();
        mStorage = FirebaseStorage.getInstance();

        // 2. Initialize UI Components
        etName = findViewById(R.id.etWorkshopName);
        etPhone = findViewById(R.id.etPhone);
        btnSave = findViewById(R.id.btnSaveWorkshop);
        progressBar = findViewById(R.id.progressBar);
        ivWorkshopImage = findViewById(R.id.ivWorkshopImage);
        
        rvRequests = findViewById(R.id.rv_service_requests);
        rvHistory = findViewById(R.id.rv_history);
        rvWorkshop = findViewById(R.id.rv_workshop);
        tabToggleGroup = findViewById(R.id.tab_buttons);
        typeToggleGroup = findViewById(R.id.type_toggle_group);

        // Setup RecyclerViews
        rvRequests.setLayoutManager(new LinearLayoutManager(this));
        rvHistory.setLayoutManager(new LinearLayoutManager(this));
        rvWorkshop.setLayoutManager(new LinearLayoutManager(this));

        pendingAdapter = new ServiceRequestAdapter(pendingList, this);
        historyAdapter = new ServiceRequestAdapter(historyList, this);
        
        rvRequests.setAdapter(pendingAdapter);
        rvHistory.setAdapter(historyAdapter);

        // Image Selection Logic
        ivWorkshopImage.setOnClickListener(v -> {
            isManagingImage = false;
            isManagingQR = false;
            openImagePicker();
        });

        // Tab Switching Logic
        tabToggleGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                if (checkedId == R.id.service_request) {
                    showTab(rvRequests);
                } else if (checkedId == R.id.history_btn) {
                    showTab(rvHistory);
                } else if (checkedId == R.id.workshop) {
                    showTab(rvWorkshop);
                    loadWorkshopDataForManagement();
                }
            }
        });

        // 3. Initialize Google Places
        if (!Places.isInitialized()) {
            Places.initialize(getApplicationContext(), "AIzaSyCvurWRiLQd1-EqQTGZLSabehb04KshgXU");
        }

        setupAutocomplete();

        // 4. Initialize Map
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        // 5. Save Button Logic
        btnSave.setOnClickListener(v -> saveWorkshopDetails());

        // 6. Navigation Buttons
        findViewById(R.id.homeButton).setOnClickListener(v -> startActivity(new Intent(this, homeActivity.class)));
        findViewById(R.id.profileButton).setOnClickListener(v -> startActivity(new Intent(this, profile.class)));
        findViewById(R.id.notificationButton).setOnClickListener(v -> startActivity(new Intent(this, notificationActivity.class)));

        loadExistingData();
        loadServiceRequests();
    }

    private void showTab(View activeTab) {
        rvRequests.setVisibility(View.GONE);
        rvHistory.setVisibility(View.GONE);
        rvWorkshop.setVisibility(View.GONE);
        activeTab.setVisibility(View.VISIBLE);
    }

    private void openImagePicker() {// This is a generic picker that works for Profile, Management, and QR images
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setType("image/*");
        imagePickerLauncher.launch(intent);
    }
    private void setupAutocomplete() {
        autocompleteFragment = (AutocompleteSupportFragment)
                getSupportFragmentManager().findFragmentById(R.id.autocomplete_fragment);

        if (autocompleteFragment != null) {
            autocompleteFragment.setPlaceFields(Arrays.asList(
                    Place.Field.ID, Place.Field.NAME, Place.Field.ADDRESS, Place.Field.LAT_LNG));
            autocompleteFragment.setCountry("MY");

            autocompleteFragment.setOnPlaceSelectedListener(new PlaceSelectionListener() {
                @Override
                public void onPlaceSelected(@NonNull Place place) {
                    selectedAddress = place.getAddress();
                    selectedLatLng = place.getLatLng();

                    if (mMap != null && selectedLatLng != null) {
                        mMap.clear();
                        mMap.addMarker(new MarkerOptions().position(selectedLatLng).title(place.getName()));
                        mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(selectedLatLng, 15f));
                    }
                }

                @Override
                public void onError(@NonNull Status status) {
                    Log.e("PlacesError", "Error: " + status.getStatusMessage());
                }
            });
        }
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;
        if (selectedLatLng != null) {
            mMap.addMarker(new MarkerOptions().position(selectedLatLng).title(selectedAddress));
            mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(selectedLatLng, 15f));
        } else {
            mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(3.1390, 101.6869), 10f));
        }
    }

    private void loadServiceRequests() {
        if (mAuth.getCurrentUser() == null) return;
        String uid = mAuth.getCurrentUser().getUid();

        mDatabase.child("ServiceRequests").orderByChild("workshopId").equalTo(uid)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        pendingList.clear();
                        historyList.clear();
                        for (DataSnapshot ds : snapshot.getChildren()) {
                            ServiceRequest req = ds.getValue(ServiceRequest.class);
                            if (req != null) {
                                if ("pending".equals(req.getStatus()) ||
                                        "accepted".equals(req.getStatus()) ||
                                        "arrived".equals(req.getStatus())) {
                                    pendingList.add(req);
                                } else {
                                    historyList.add(req);
                                }
                            }
                        }
                        pendingAdapter.notifyDataSetChanged();
                        historyAdapter.notifyDataSetChanged();
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {}
                });
    }

    @Override
    public void onViewReceipt(ServiceRequest request) {
        // We reuse the ReceiptSummaryActivity because it already knows how to fetch
        // and display the receipt for a specific request ID
        Intent intent = new Intent(this, ServiceRequestDetailActivity.class);
        intent.putExtra("service_request", request);
        startActivity(intent);
    }

    @Override
    public void onViewSummary(ServiceRequest request) {
        // This allows the workshop to jump back into the Receipt Summary
        // if they accidentally closed the app before hitting "Payment Complete"
        Intent intent = new Intent(this, ReceiptSummaryActivity.class);
        intent.putExtra("service_request", request);
        startActivity(intent);
    }

    @Override
    public void onAccept(ServiceRequest request) {
        updateRequestStatus(request.getRequestId(), "accepted");

        
        // Open Navigation Page
        Intent intent = new Intent(this, NavigationActivity.class);
        intent.putExtra("service_request", request);
        startActivity(intent);
    }

    @Override
    public void onDecline(ServiceRequest request) {
        updateRequestStatus(request.getRequestId(), "declined");
    }

    private void updateRequestStatus(String requestId, String status) {
        mDatabase.child("ServiceRequests").child(requestId).child("status").setValue(status)
                .addOnSuccessListener(aVoid -> Toast.makeText(this, "Request " + status, Toast.LENGTH_SHORT).show());
    }

    @Override
    public void onArrived(ServiceRequest request) {
        // This updates the status to 'arrived' in Firebase
        updateRequestStatus(request.getRequestId(), "arrived");
        Toast.makeText(this, "Marked as Arrived", Toast.LENGTH_SHORT).show();
    }

    private void saveWorkshopDetails() {
        String name = etName.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        if (mAuth.getCurrentUser() == null) return;
        String uid = mAuth.getCurrentUser().getUid();

        List<Integer> checkedIds = typeToggleGroup.getCheckedButtonIds();
        if (name.isEmpty() || selectedAddress.isEmpty() || selectedLatLng == null || checkedIds.isEmpty()) {
            Toast.makeText(this, "Please fill all details and select one Service Type", Toast.LENGTH_SHORT).show();
            return;
        }

        ArrayList<String> workshopTypes = new ArrayList<>();
        if (checkedIds.contains(R.id.btn_car)) workshopTypes.add("Car");
        if (checkedIds.contains(R.id.btn_bike)) workshopTypes.add("Bike");
        if (checkedIds.contains(R.id.btn_towing)) workshopTypes.add("Towing");

        progressBar.setVisibility(View.VISIBLE);
        btnSave.setEnabled(false);

        if (imageUri != null) {
            StorageReference imageRef = mStorage.getReference().child("workshop_images/" + uid + ".jpg");
            imageRef.putFile(imageUri).addOnSuccessListener(taskSnapshot -> {
                imageRef.getDownloadUrl().addOnSuccessListener(uri -> {
                    uploadDataWithImageUrl(name, phone, selectedAddress, selectedLatLng, workshopTypes, uri.toString(), uid, true, new ArrayList<>());
                });
            }).addOnFailureListener(e -> {
                progressBar.setVisibility(View.GONE);
                btnSave.setEnabled(true);
                Toast.makeText(workshop.this, "Image Upload Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            });
        } else {
            uploadDataWithImageUrl(name, phone, selectedAddress, selectedLatLng, workshopTypes, existingImageUrl, uid, true, new ArrayList<>());
        }
    }

    private void uploadDataWithImageUrl(String name, String phone, String address, LatLng latLng,
                                        ArrayList<String> types, String url, String uid,
                                        boolean isOpen, ArrayList<String> specificServices) {

        // 1. Prepare the data map
        Map<String, Object> workshopInfo = new HashMap<>();
        workshopInfo.put("workshopName", name);
        workshopInfo.put("phone", phone);
        workshopInfo.put("address", address);
        workshopInfo.put("latitude", latLng.latitude);
        workshopInfo.put("longitude", latLng.longitude);
        workshopInfo.put("types", types);
        workshopInfo.put("imageUrl", url);
        workshopInfo.put("qrImageUrl", existingQrImageUrl); // Maintain existing QR if any
        workshopInfo.put("open", isOpen);
        workshopInfo.put("specificServices", specificServices);

        // 2. Multi-path update for shared database logic
        // This updates both the User profile and the public Workshop list
        Map<String, Object> childUpdates = new HashMap<>();
        childUpdates.put("/users/" + uid + "/workshopDetails", workshopInfo);
        childUpdates.put("/workshops/" + uid, workshopInfo);

        // 3. Execute the update
        mDatabase.updateChildren(childUpdates).addOnCompleteListener(task -> {
            progressBar.setVisibility(View.GONE);
            btnSave.setEnabled(true);

            if (task.isSuccessful()) {
                Toast.makeText(workshop.this, "Workshop Profile Updated!", Toast.LENGTH_SHORT).show();

                // --- CRITICAL UI LOGIC ---
                // 4. Hide the Registration Card (detailsCard)
                findViewById(R.id.detailsCard).setVisibility(View.GONE);

                // 5. Show the Main Dashboard (Requests, History, Management tabs)
                findViewById(R.id.detail).setVisibility(View.VISIBLE);

                // 6. Refresh the management tab immediately so the new data is visible
                loadWorkshopDataForManagement();

            } else {
                String error = task.getException() != null ? task.getException().getMessage() : "Unknown error";
                Toast.makeText(workshop.this, "Update Failed: " + error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadExistingData() {if (mAuth.getCurrentUser() == null) return;
        String uid = mAuth.getCurrentUser().getUid();

        mDatabase.child("workshops").child(uid).get().addOnSuccessListener(snapshot -> {
            if (snapshot.exists()) {
                // LOGIC: Existing User - Hide Registration, Show Management
                findViewById(R.id.detailsCard).setVisibility(View.GONE);
                findViewById(R.id.detail).setVisibility(View.VISIBLE); // Show the tabs/lists

                etName.setText(snapshot.child("workshopName").getValue(String.class));
                etPhone.setText(snapshot.child("phone").getValue(String.class));

                String addr = snapshot.child("address").getValue(String.class);
                Double lat = snapshot.child("latitude").getValue(Double.class);
                Double lng = snapshot.child("longitude").getValue(Double.class);
                existingImageUrl = snapshot.child("imageUrl").getValue(String.class);
                existingQrImageUrl = snapshot.child("qrImageUrl").getValue(String.class);

                if (existingImageUrl != null && !existingImageUrl.isEmpty()) {
                    Glide.with(this).load(existingImageUrl).into(ivWorkshopImage);
                }

                if (addr != null && lat != null && lng != null) {
                    selectedAddress = addr;
                    selectedLatLng = new LatLng(lat, lng);
                    if (autocompleteFragment != null) {
                        autocompleteFragment.setText(addr);
                    }
                    if (mMap != null) {
                        mMap.addMarker(new MarkerOptions().position(selectedLatLng).title(addr));
                        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(selectedLatLng, 15f));
                    }
                }

                // Restore Vehicle Type Checkboxes
                if (snapshot.hasChild("types")) {
                    DataSnapshot typesSnapshot = snapshot.child("types");
                    for (DataSnapshot type : typesSnapshot.getChildren()) {
                        String t = type.getValue(String.class);
                        if ("Car".equals(t)) typeToggleGroup.check(R.id.btn_car);
                        if ("Bike".equals(t)) typeToggleGroup.check(R.id.btn_bike);
                        if ("Towing".equals(t)) typeToggleGroup.check(R.id.btn_towing);
                    }
                }
            } else {
                // LOGIC: New User - Show Registration Card, Hide Everything else
                findViewById(R.id.detailsCard).setVisibility(View.VISIBLE);
                findViewById(R.id.detail).setVisibility(View.GONE);
            }
        });
    }

    private void loadWorkshopDataForManagement() {
        if (mAuth.getCurrentUser() == null) return;
        String uid = mAuth.getCurrentUser().getUid();

        mDatabase.child("workshops").child(uid).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    WorkshopModel model = snapshot.getValue(WorkshopModel.class);
                    workshopAdapter = new WorkshopAdapter(model, workshop.this);
                    rvWorkshop.setAdapter(workshopAdapter);
                } else {
                    Toast.makeText(workshop.this, "Register your workshop first", Toast.LENGTH_SHORT).show();
                    tabToggleGroup.check(R.id.service_request); // Fallback
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    @Override
    public void onUpdateClick(WorkshopModel updatedModel) {
        String uid = mAuth.getCurrentUser().getUid();
        progressBar.setVisibility(View.VISIBLE);


        updatedModel.setQrImageUrl(existingQrImageUrl);

        if (imageUri != null && imageUri.toString().startsWith("content://")) {
            StorageReference imageRef = mStorage.getReference().child("workshop_images/" + uid + ".jpg");
            imageRef.putFile(imageUri).addOnSuccessListener(taskSnapshot -> {
                imageRef.getDownloadUrl().addOnSuccessListener(uri -> {
                    updatedModel.setImageUrl(uri.toString());
                    saveUpdatedModel(uid, updatedModel);
                });
            }).addOnFailureListener(e -> {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(workshop.this, "Image Update Failed", Toast.LENGTH_SHORT).show();
            });
        } else {
            saveUpdatedModel(uid, updatedModel);
        }
    }

    private void saveUpdatedModel(String uid, WorkshopModel model) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("/users/" + uid + "/workshopDetails", model);
        updates.put("/workshops/" + uid, model);

        mDatabase.updateChildren(updates).addOnCompleteListener(task -> {
            progressBar.setVisibility(View.GONE);
            if (task.isSuccessful()) {
                Toast.makeText(workshop.this, "Workshop Updated!", Toast.LENGTH_SHORT).show();
                imageUri = null;
            } else {
                Toast.makeText(workshop.this, "Update Failed", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onImageEditClick() {
        isManagingImage = true;
        isManagingQR = false;
        openImagePicker();
    }

    @Override
    public void onQrEditClick() {
        isManagingImage = false; // Reset
        isManagingQR = true;     // Set this
        openImagePicker();
    }

    @Override
    public void onStatusToggle(boolean isOpen) {
        String uid = mAuth.getCurrentUser().getUid();
        mDatabase.child("workshops").child(uid).child("open").setValue(isOpen);
        mDatabase.child("users").child(uid).child("workshopDetails").child("open").setValue(isOpen);
        Toast.makeText(this, "Status: " + (isOpen ? "Open" : "Closed"), Toast.LENGTH_SHORT).show();
    }
    @Override
    public void onComplete(ServiceRequest request) {
        // Open the form where they add prices and parts
        Intent intent = new Intent(this, CompletionFormActivity.class);
        intent.putExtra("service_request", request);
        startActivity(intent);
    }


    private void uploadQrToFirebase(Uri uri) {
        if (mAuth.getCurrentUser() == null) return;
        String uid = mAuth.getCurrentUser().getUid();

        progressBar.setVisibility(View.VISIBLE);

        // 1. Create Storage Reference for the QR Code
        StorageReference qrRef = mStorage.getReference().child("workshop_qrs/" + uid + ".jpg");

        // 2. Upload file
        qrRef.putFile(uri).addOnSuccessListener(taskSnapshot -> {
            // 3. Get the Download URL
            qrRef.getDownloadUrl().addOnSuccessListener(downloadUri -> {
                existingQrImageUrl = downloadUri.toString();

                // 4. Update the Database in both locations (Shared Database Logic)
                Map<String, Object> updates = new HashMap<>();
                updates.put("/workshops/" + uid + "/qrImageUrl", existingQrImageUrl);
                updates.put("/users/" + uid + "/workshopDetails/qrImageUrl", existingQrImageUrl);

                mDatabase.updateChildren(updates).addOnCompleteListener(task -> {
                    progressBar.setVisibility(View.GONE);
                    if (task.isSuccessful()) {
                        Toast.makeText(this, "QR Code Uploaded successfully!", Toast.LENGTH_SHORT).show();
                        // Refresh the management adapter if it's visible
                        loadWorkshopDataForManagement();
                    }
                });
            });
        }).addOnFailureListener(e -> {
            progressBar.setVisibility(View.GONE);
            Toast.makeText(this, "QR Upload Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        });
    }

}

