package com.tolltrack.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class RateValidator {
 private RateValidator(){}
 public record ValidRate(String name,BigDecimal amount){}
 public static ValidRate validate(String name,BigDecimal amount){if(name==null||name.trim().isEmpty())throw new IllegalArgumentException("Category name is required.");String n=name.trim();if(n.length()>80)throw new IllegalArgumentException("Category name must be 80 characters or fewer.");if(amount==null)throw new IllegalArgumentException("Enter a toll rate.");if(amount.signum()<0)throw new IllegalArgumentException("Toll rate cannot be negative.");if(amount.scale()>2)throw new IllegalArgumentException("Toll rate can have at most two decimal places.");if(amount.precision()>12)throw new IllegalArgumentException("Toll rate is too large.");return new ValidRate(n,amount.setScale(2,RoundingMode.UNNECESSARY));}
}
