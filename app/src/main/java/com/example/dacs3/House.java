package com.example.dacs3;

import com.google.firebase.firestore.DocumentSnapshot;

public class House {
    private final String id;
    private final String title, address, price, contactPhone;
    private final int imageResId;
    private final double latitude, longitude;
    private final Float distanceMeters;

    public House(String id, String title, String address, String price, int imageResId,
                 String contactPhone, double latitude, double longitude) {
        this(id, title, address, price, imageResId, contactPhone, latitude, longitude, null);
    }

    private House(String id, String title, String address, String price, int imageResId,
                  String contactPhone, double latitude, double longitude, Float distanceMeters) {
        this.id = id; this.title = title; this.address = address; this.price = price; this.contactPhone = contactPhone;
        this.imageResId = imageResId; this.latitude = latitude; this.longitude = longitude;
        this.distanceMeters = distanceMeters;
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getAddress() { return address; }
    public String getPrice() { return price; }
    public String getContactPhone() { return contactPhone; }
    public int getImageResId() { return imageResId; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public Float getDistanceMeters() { return distanceMeters; }
    public House withDistanceMeters(float distance) {
        return new House(id, title, address, price, imageResId, contactPhone, latitude, longitude, distance);
    }

    public static House fromDocument(DocumentSnapshot document, String formattedPrice) {
        Number latitude = document.get("latitude", Number.class);
        Number longitude = document.get("longitude", Number.class);
        if (latitude == null || longitude == null) return null;
        String title = document.getString("title");
        String address = document.getString("address");
        String phone = document.getString("phone");
        if (title == null || address == null || phone == null) return null;
        return new House(document.getId(), title, address, formattedPrice, R.drawable.background, phone,
                latitude.doubleValue(), longitude.doubleValue());
    }
}
