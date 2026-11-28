package com.primehaven.property.controller;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public class PropertyRequest {

    @NotBlank(message = "Property title is required")
    private String title;

    private String description;

    @NotBlank(message = "Property location is required")
    private String location;

    @Positive(message = "Price must be greater than zero")
    private double price;

    private String status; // Optional: defaults to AVAILABLE if null/blank

    public PropertyRequest() {
    }

    public PropertyRequest(String title, String description, String location, double price, String status) {
        this.title = title;
        this.description = description;
        this.location = location;
        this.price = price;
        this.status = status;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
