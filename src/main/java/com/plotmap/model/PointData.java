package com.plotmap.model;

public class PointData {

    private String name;
    private double longitude;
    private double latitude;
    private String description;
    private String type;
    private String genre;
    private String info1;
    private String info2;

    public PointData(
            String name,
            double longitude,
            double latitude,
            String description,
            String type,
            String genre,
            String info1,
            String info2
    ) {
        setName(name);
        setLongitude(longitude);
        setLatitude(latitude);
        setDescription(description);
        setType(type);
        setGenre(genre);
        setInfo1(info1);
        setInfo2(info2);
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "Le nom du point est obligatoire."
            );
        }

        this.name = name;
    }

    public double getLongitude() {
        return longitude;
    }

    public void setLongitude(double longitude) {
        if (!Double.isFinite(longitude)
                || longitude < -180
                || longitude > 180) {
            throw new IllegalArgumentException(
                    "Longitude invalide."
            );
        }

        this.longitude = longitude;
    }

    public double getLatitude() {
        return latitude;
    }

    public void setLatitude(double latitude) {
        if (!Double.isFinite(latitude)
                || latitude < -90
                || latitude > 90) {
            throw new IllegalArgumentException(
                    "Latitude invalide."
            );
        }

        this.latitude = latitude;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = normalize(description);
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = normalize(type);
    }

    public String getGenre() {
        return genre;
    }

    public void setGenre(String genre) {
        this.genre = normalize(genre);
    }

    public String getInfo1() {
        return info1;
    }

    public void setInfo1(String info1) {
        this.info1 = normalize(info1);
    }

    public String getInfo2() {
        return info2;
    }

    public void setInfo2(String info2) {
        this.info2 = normalize(info2);
    }

    private String normalize(String value) {
        return value == null ? "" : value;
    }

    @Override
    public String toString() {
        return name + " (" + longitude + ", " + latitude + ")";
    }
}