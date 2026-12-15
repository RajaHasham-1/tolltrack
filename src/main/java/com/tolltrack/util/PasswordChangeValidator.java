package com.tolltrack.util;

import java.util.Arrays;

public final class PasswordChangeValidator {
 private PasswordChangeValidator(){}
 public static void validate(char[] current,char[] next,char[] confirmation){if(current==null||current.length==0)throw new IllegalArgumentException("Enter your current password.");AccountValidator.validatePassword(next);if(confirmation==null||!Arrays.equals(next,confirmation))throw new IllegalArgumentException("New password and confirmation do not match.");if(Arrays.equals(current,next))throw new IllegalArgumentException("Choose a new password different from your current password.");}
}
