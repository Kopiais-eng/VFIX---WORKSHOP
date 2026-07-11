package com.example.workshopapp;

import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.PolylineOptions;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class NavigationActivity extends AppCompatActivity implements OnMapReadyCallback {

    private GoogleMap mMap;
    private ServiceRequest request;
    private DatabaseReference mDatabase;
    private LatLng workshopLatLng;
    
    private TextView tvDistance, tvEstimatedArrive;
    private CardView customerDetailCard;

    private static final String GOOGLE_API_KEY = "AIzaSyCvurWRiLQd1-EqQTGZLSabehb04KshgXU";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_navigation);

        mDatabase = FirebaseDatabase.getInstance().getReference();
        request = (ServiceRequest) getIntent().getSerializableExtra("service_request");

        if (request == null) {
            Toast.makeText(this, "Error: Request data missing", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Initialize UI
        tvDistance = findViewById(R.id.tvDistance);
        tvEstimatedArrive = findViewById(R.id.tvEstimatedArrive);
        customerDetailCard = findViewById(R.id.customerDetailCard);
        
        // Populate Customer Details (including Vehicle Brand and Plate No)
        ((TextView)findViewById(R.id.tvCustomerName)).setText(request.getTravellerName());
        ((TextView)findViewById(R.id.tvCustomerTopic)).setText("Topic: " + request.getTopic());
        ((TextView)findViewById(R.id.tvCustomerDescription)).setText(request.getDescription());
        
        TextView tvBrand = findViewById(R.id.tvCustomerBrand);
        TextView tvPlate = findViewById(R.id.tvCustomerPlate);
        
        if (tvBrand != null) tvBrand.setText("Brand: " + (request.getVehicleBrand() != null ? request.getVehicleBrand() : "--"));
        if (tvPlate != null) tvPlate.setText("Plate: " + (request.getPlateNo() != null ? request.getPlateNo() : "--"));

        // Setup Map
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map_navigation);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        // Button Click Listeners
        findViewById(R.id.btnShowCustomerDetails).setOnClickListener(v -> customerDetailCard.setVisibility(View.VISIBLE));
        findViewById(R.id.btnCloseDetails).setOnClickListener(v -> customerDetailCard.setVisibility(View.GONE));
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnArrived).setOnClickListener(v -> markAsArrived());
        findViewById(R.id.fabGoogleMaps).setOnClickListener(v -> openInGoogleMaps());

        loadWorkshopLocation();
    }

    private void loadWorkshopLocation() {
        String uid = request.getWorkshopId();
        mDatabase.child("workshops").child(uid).get().addOnSuccessListener(snapshot -> {
            if (snapshot.exists()) {
                Double lat = snapshot.child("latitude").getValue(Double.class);
                Double lng = snapshot.child("longitude").getValue(Double.class);
                if (lat != null && lng != null) {
                    workshopLatLng = new LatLng(lat, lng);
                    fetchRouteAndDistance();
                }
            }
        });
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;
        fetchRouteAndDistance();
    }

    private void fetchRouteAndDistance() {
        if (mMap == null || workshopLatLng == null || request == null) return;

        LatLng travellerLatLng = new LatLng(request.getLatitude(), request.getLongitude());

        mMap.clear();
        mMap.addMarker(new MarkerOptions().position(workshopLatLng).title("Workshop").icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)));
        mMap.addMarker(new MarkerOptions().position(travellerLatLng).title(request.getTravellerName()));

        String url = "https://maps.googleapis.com/maps/api/directions/json?origin=" 
                + workshopLatLng.latitude + "," + workshopLatLng.longitude 
                + "&destination=" + travellerLatLng.latitude + "," + travellerLatLng.longitude 
                + "&mode=driving&key=" + GOOGLE_API_KEY;
        
        new FetchRouteTask().execute(url);

        LatLngBounds bounds = new LatLngBounds.Builder().include(workshopLatLng).include(travellerLatLng).build();
        try {
            mMap.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, 150));
        } catch (Exception e) {
            mMap.moveCamera(CameraUpdateFactory.newLatLngBounds(bounds, 150));
        }
    }

    private class FetchRouteTask extends AsyncTask<String, Void, String> {
        @Override
        protected String doInBackground(String... urls) {
            StringBuilder result = new StringBuilder();
            try {
                URL url = new URL(urls[0]);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                String line;
                while ((line = reader.readLine()) != null) result.append(line);
                reader.close();
            } catch (Exception e) { Log.e("NavTask", e.getMessage()); }
            return result.toString();
        }

        @Override
        protected void onPostExecute(String result) {
            try {
                JSONObject jsonObject = new JSONObject(result);
                JSONArray routes = jsonObject.getJSONArray("routes");
                if (routes.length() > 0) {
                    JSONObject route = routes.getJSONObject(0);
                    
                    JSONArray legs = route.getJSONArray("legs");
                    if (legs.length() > 0) {
                        JSONObject leg = legs.getJSONObject(0);
                        String distText = leg.getJSONObject("distance").getString("text");
                        String timeText = leg.getJSONObject("duration").getString("text");
                        
                        tvDistance.setText("Distance: " + distText);
                        tvEstimatedArrive.setText("Estimated Arrive: " + timeText);

                        // Save these values to Firebase so the Traveller side can see them
                        Map<String, Object> updates = new HashMap<>();
                        updates.put("distance", distText);
                        updates.put("estimatedTime", timeText);
                        mDatabase.child("ServiceRequests").child(request.getRequestId()).updateChildren(updates);
                    }

                    String encodedString = route.getJSONObject("overview_polyline").getString("points");
                    List<LatLng> list = decodePoly(encodedString);
                    mMap.addPolyline(new PolylineOptions().addAll(list).width(12).color(Color.parseColor("#4A90E2")).geodesic(true));
                }
            } catch (Exception e) { Log.e("Nav", "Error", e); }
        }
    }

    private List<LatLng> decodePoly(String encoded) {
        List<LatLng> poly = new ArrayList<>();
        int index = 0, len = encoded.length(), lat = 0, lng = 0;
        while (index < len) {
            int b, shift = 0, result = 0;
            do { b = encoded.charAt(index++) - 63; result |= (b & 0x1f) << shift; shift += 5; } while (b >= 0x20);
            lat += ((result & 1) != 0 ? ~(result >> 1) : (result >> 1));
            shift = 0; result = 0;
            do { b = encoded.charAt(index++) - 63; result |= (b & 0x1f) << shift; shift += 5; } while (b >= 0x20);
            lng += ((result & 1) != 0 ? ~(result >> 1) : (result >> 1));
            poly.add(new LatLng((double) lat / 1E5, (double) lng / 1E5));
        }
        return poly;
    }

    private void markAsArrived() {
        mDatabase.child("ServiceRequests").child(request.getRequestId()).child("status").setValue("arrived")
                .addOnSuccessListener(aVoid -> {
                    Intent intent = new Intent(NavigationActivity.this, CompletionFormActivity.class);
                    intent.putExtra("service_request", request);
                    startActivity(intent);
                    finish();
                });
    }

    private void openInGoogleMaps() {
        Uri gmmIntentUri = Uri.parse("google.navigation:q=" + request.getLatitude() + "," + request.getLongitude());
        Intent mapIntent = new Intent(Intent.ACTION_VIEW, gmmIntentUri);
        mapIntent.setPackage("com.google.android.apps.maps");
        startActivity(mapIntent);
    }
}