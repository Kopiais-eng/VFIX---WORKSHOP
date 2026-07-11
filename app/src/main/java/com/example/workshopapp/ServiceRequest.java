package com.example.workshopapp;

import java.io.Serializable;
import java.util.Map;

public class ServiceRequest implements Serializable {
    private String requestId;
    private String userId;
    private String travellerName;
    private String workshopId;
    private String workshopName;
    private String category;
    private String topic;
    private String description;
    private String status;
    private long timestamp;
    private double latitude;
    private double longitude;
    private String plateNo;      // New field
    private String vehicleBrand; // New field
    
    // Additional fields for alignment
    private String estimatedTime;
    private String distance;
    private Map<String, Object> completionDetails;

    public ServiceRequest() {
        // Required for Firebase
    }

    public ServiceRequest(String requestId, String userId, String travellerName, String workshopId, 
                          String workshopName, String category, String topic, String description, 
                          String status, long timestamp, double latitude, double longitude,
                          String plateNo, String vehicleBrand) {
        this.requestId = requestId;
        this.userId = userId;
        this.travellerName = travellerName;
        this.workshopId = workshopId;
        this.workshopName = workshopName;
        this.category = category;
        this.topic = topic;
        this.description = description;
        this.status = status;
        this.timestamp = timestamp;
        this.latitude = latitude;
        this.longitude = longitude;
        this.plateNo = plateNo;
        this.vehicleBrand = vehicleBrand;
    }

    // Getters and Setters
    public String getRequestId() { return requestId; }
    public void setRequestId(String requestId) { this.requestId = requestId; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getTravellerName() { return travellerName; }
    public void setTravellerName(String travellerName) { this.travellerName = travellerName; }

    public String getWorkshopId() { return workshopId; }
    public void setWorkshopId(String workshopId) { this.workshopId = workshopId; }

    public String getWorkshopName() { return workshopName; }
    public void setWorkshopName(String workshopName) { this.workshopName = workshopName; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }

    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }

    public String getPlateNo() { return plateNo; }
    public void setPlateNo(String plateNo) { this.plateNo = plateNo; }

    public String getVehicleBrand() { return vehicleBrand; }
    public void setVehicleBrand(String vehicleBrand) { this.vehicleBrand = vehicleBrand; }

    public String getEstimatedTime() { return estimatedTime; }
    public void setEstimatedTime(String estimatedTime) { this.estimatedTime = estimatedTime; }

    public String getDistance() { return distance; }
    public void setDistance(String distance) { this.distance = distance; }

    public Map<String, Object> getCompletionDetails() { return completionDetails; }
    public void setCompletionDetails(Map<String, Object> completionDetails) { this.completionDetails = completionDetails; }
}