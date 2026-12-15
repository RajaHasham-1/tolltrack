package com.tolltrack.model;

public record UserAccount(long userId,String username,String fullName,Role role,boolean active) { }
