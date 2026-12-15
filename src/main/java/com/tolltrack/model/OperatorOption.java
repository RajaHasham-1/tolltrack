package com.tolltrack.model;

public record OperatorOption(long userId, String fullName) {
    @Override public String toString() { return fullName; }
}
