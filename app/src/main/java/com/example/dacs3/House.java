package com.example.dacs3;

import com.google.firebase.firestore.DocumentSnapshot;

public class House {
    private final String id;
    private final String title, address, price, contactPhone;
    private final String imageData;
    private final int imageResId;
    private final double latitude, longitude;
    private final Float distanceMeters;

    public House(String id, String title, String address, String price, int imageResId,
                 String contactPhone, double latitude, double longitude) {
        this(id, title, address, price, imageResId, contactPhone, latitude, longitude, null, null);
    }

    private House(String id, String title, String address, String price, int imageResId,
                  String contactPhone, double latitude, double longitude, Float distanceMeters, String imageData) {
        this.id = id; this.title = title; this.address = address; this.price = price; this.contactPhone = contactPhone;
        this.imageResId = imageResId; this.latitude = latitude; this.longitude = longitude;
        this.distanceMeters = distanceMeters;
        this.imageData = imageData;
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getAddress() { return address; }
    public String getPrice() { return price; }
    public String getContactPhone() { return contactPhone; }
    public int getImageResId() { return imageResId; }
    public String getImageData() { return imageData; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public Float getDistanceMeters() { return distanceMeters; }
    public House withDistanceMeters(float distance) {
        return new House(id, title, address, price, imageResId, contactPhone, latitude, longitude, distance, imageData);
    }

    public static House fromDocument(DocumentSnapshot document, String formattedPrice) {
        Object rawLatitude = document.get("latitude");
        Object rawLongitude = document.get("longitude");
        Object rawTitle = document.get("title");
        Object rawAddress = document.get("address");
        Object rawPhone = document.get("phone");
        if (!(rawLatitude instanceof Number) || !(rawLongitude instanceof Number)
                || !(rawTitle instanceof String) || !(rawAddress instanceof String)
                || !(rawPhone instanceof String)) return null;
        double latitude = ((Number) rawLatitude).doubleValue();
        double longitude = ((Number) rawLongitude).doubleValue();
        if (!Double.isFinite(latitude) || !Double.isFinite(longitude)
                || Math.abs(latitude) > 90 || Math.abs(longitude) > 180) return null;
        String title = (String) rawTitle;
        String address = (String) rawAddress;
        String phone = (String) rawPhone;
        Object rawImage = document.get("imageData");
        String imageData = rawImage instanceof String ? (String) rawImage : null;
        return new House(document.getId(), title, address, formattedPrice, R.drawable.rental_banner_living, phone,
                latitude, longitude, null, imageData);
    }
}
