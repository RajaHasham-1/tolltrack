package com.tolltrack.util;
import static org.junit.jupiter.api.Assertions.*;import org.junit.jupiter.api.Test;
class PasswordChangeValidatorTest{
 @Test void acceptsDifferentConfirmedPassword(){assertDoesNotThrow(()->PasswordChangeValidator.validate("old password".toCharArray(),"a-new-safe-password".toCharArray(),"a-new-safe-password".toCharArray()));}
 @Test void rejectsMismatchShortAndUnchangedPassword(){assertThrows(IllegalArgumentException.class,()->PasswordChangeValidator.validate("old password".toCharArray(),"a-new-safe-password".toCharArray(),"different".toCharArray()));assertThrows(IllegalArgumentException.class,()->PasswordChangeValidator.validate("old password".toCharArray(),"short".toCharArray(),"short".toCharArray()));assertThrows(IllegalArgumentException.class,()->PasswordChangeValidator.validate("same long password".toCharArray(),"same long password".toCharArray(),"same long password".toCharArray()));}
}
