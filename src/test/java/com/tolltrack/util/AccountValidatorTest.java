package com.tolltrack.util;
import static org.junit.jupiter.api.Assertions.*;import com.tolltrack.model.Role;import org.junit.jupiter.api.Test;
class AccountValidatorTest{
 @Test void validatesAndNormalizesAccountProfile(){var p=AccountValidator.profile(" op1 "," Operator One ",Role.OPERATOR);assertEquals("op1",p.username());assertEquals("Operator One",p.fullName());}
 @Test void rejectsBlankUsernameNameAndRole(){assertThrows(IllegalArgumentException.class,()->AccountValidator.profile(" ","Name",Role.ADMIN));assertThrows(IllegalArgumentException.class,()->AccountValidator.profile("admin"," ",Role.ADMIN));assertThrows(IllegalArgumentException.class,()->AccountValidator.profile("admin","Name",null));}
}
