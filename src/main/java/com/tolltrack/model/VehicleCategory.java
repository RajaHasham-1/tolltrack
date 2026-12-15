package com.tolltrack.model;

public record VehicleCategory(long categoryId, String name) {
    @Override public String toString() { return name; }
}
