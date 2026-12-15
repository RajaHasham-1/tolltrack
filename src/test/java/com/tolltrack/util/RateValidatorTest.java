package com.tolltrack.util;
import static org.junit.jupiter.api.Assertions.*;import java.math.BigDecimal;import org.junit.jupiter.api.Test;
class RateValidatorTest{
 @Test void trimsNamesAndKeepsMoneyToTwoPlaces(){var rate=RateValidator.validate(" Car ",new BigDecimal("12.50"));assertEquals("Car",rate.name());assertEquals(new BigDecimal("12.50"),rate.amount());}
 @Test void rejectsMissingNegativeExcessPrecisionAndOversizeRates(){assertThrows(IllegalArgumentException.class,()->RateValidator.validate(" ",BigDecimal.ONE));assertThrows(IllegalArgumentException.class,()->RateValidator.validate("Car",new BigDecimal("-0.01")));assertThrows(IllegalArgumentException.class,()->RateValidator.validate("Car",new BigDecimal("1.001")));assertThrows(IllegalArgumentException.class,()->RateValidator.validate("Car",new BigDecimal("10000000000.00")));}
}
