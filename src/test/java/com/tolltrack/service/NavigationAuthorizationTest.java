package com.tolltrack.service;
import static org.junit.jupiter.api.Assertions.*;import com.tolltrack.model.*;import org.junit.jupiter.api.Test;
class NavigationAuthorizationTest{
 @Test void adminOnlyNavigationDoesNotAuthorizeOperator(){var store=new SessionStore();store.establish(new AuthenticatedSession(2,"op","Operator",Role.OPERATOR,9));var nav=new NavigationService(store);assertThrows(SecurityException.class,()->nav.authorize(NavigationService.Screen.TOLL_RATES));assertThrows(SecurityException.class,()->nav.authorize(NavigationService.Screen.USER_MANAGEMENT));assertTrue(nav.authorize(NavigationService.Screen.CHANGE_PASSWORD).isPresent());}
}
