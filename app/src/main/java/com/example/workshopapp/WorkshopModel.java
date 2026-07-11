package com.example.workshopapp;

import java.util.ArrayList;
import java.util.List;

public class WorkshopModel {
    private String workshopName;
    private String phone;
    private String address;
    private double latitude;
    private double longitude;
    private String imageUrl;
    private List<String> types;
    private List<String> specificServices; // New field for detailed services
    private boolean open;
    private String qrImageUrl;

    public WorkshopModel() {
        this.specificServices = new ArrayList<>();
    }
    public String getQrImageUrl() { return qrImageUrl; }public void setQrImageUrl(String qrImageUrl) { this.qrImageUrl = qrImageUrl; }

    public String getWorkshopName() { return workshopName; }
    public void setWorkshopName(String workshopName) { this.workshopName = workshopName; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }

    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public List<String> getTypes() { return types; }
    public void setTypes(List<String> types) { this.types = types; }

    public List<String> getSpecificServices() { return specificServices; }
    public void setSpecificServices(List<String> specificServices) { this.specificServices = specificServices; }

    public boolean isOpen() { return open; }
    public void setOpen(boolean open) { this.open = open; }
}