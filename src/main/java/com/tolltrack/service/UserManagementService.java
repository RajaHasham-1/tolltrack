package com.tolltrack.service;

import com.tolltrack.dao.UserAdminDao;
import com.tolltrack.model.*;
import com.tolltrack.util.*;
import java.util.List;

public final class UserManagementService {
 private final SessionStore sessions;private final UserAdminDao dao;
 public UserManagementService(SessionStore s,UserAdminDao d){sessions=s;dao=d;}
 public List<UserAccount> list(){requireAdmin();return dao.list();}
 public void create(String username,String fullName,Role role,char[] password){var actor=requireAdmin();var profile=AccountValidator.profile(username,fullName,role);AccountValidator.validatePassword(password);if(dao.usernameExists(profile.username()))throw new IllegalArgumentException("That username is already in use.");dao.create(profile.username(),profile.fullName(),profile.role(),PasswordHasher.hash(password),actor.userId());}
 public void update(long id,String username,String name,Role role,boolean active){var actor=requireAdmin();var p=AccountValidator.profile(username,name,role);if(id==actor.userId()&&(!active||role!=actor.role()))throw new IllegalArgumentException("You cannot deactivate your own account or change your own role while signed in.");if(dao.usernameExistsForOther(id,p.username()))throw new IllegalArgumentException("That username is already in use.");dao.update(id,p.username(),p.fullName(),p.role(),active,actor.userId());}
 private AuthenticatedSession requireAdmin(){var s=sessions.current().orElseThrow(()->new SecurityException("Sign in is required."));if(s.role()!=Role.ADMIN)throw new SecurityException("Administrator access is required.");return s;}
}



