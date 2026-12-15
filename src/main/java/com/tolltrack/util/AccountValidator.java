package com.tolltrack.util;

import com.tolltrack.model.Role;

public final class AccountValidator {
 public static final int MIN_PASSWORD_LENGTH=12;
 private AccountValidator(){}
 public record Profile(String username,String fullName,Role role){ }
 public static Profile profile(String username,String fullName,Role role){if(username==null||username.trim().isEmpty())throw new IllegalArgumentException("Username is required.");String u=username.trim();if(u.length()>80)throw new IllegalArgumentException("Username must be 80 characters or fewer.");if(fullName==null||fullName.trim().isEmpty())throw new IllegalArgumentException("Full name is required.");String n=fullName.trim();if(n.length()>160)throw new IllegalArgumentException("Full name must be 160 characters or fewer.");if(role==null)throw new IllegalArgumentException("Choose an account role.");return new Profile(u,n,role);}
 public static void validatePassword(char[] password){if(password==null||password.length<MIN_PASSWORD_LENGTH)throw new IllegalArgumentException("Password must be at least 12 characters.");}
}
