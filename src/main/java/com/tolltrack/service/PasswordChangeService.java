package com.tolltrack.service;

import com.tolltrack.dao.UserAdminDao;
import com.tolltrack.model.SessionStore;
import com.tolltrack.util.*;

public final class PasswordChangeService {
 private final SessionStore sessions;private final UserAdminDao users;
 public PasswordChangeService(SessionStore s,UserAdminDao u){sessions=s;users=u;}
 public void change(char[] current,char[] next,char[] confirmation){PasswordChangeValidator.validate(current,next,confirmation);var session=sessions.current().orElseThrow(()->new SecurityException("Sign in is required."));String hash=users.passwordHash(session.userId()).orElseThrow(()->new SecurityException("This account is inactive."));if(!PasswordHasher.verify(current,hash))throw new SecurityException("Current password is incorrect.");users.replacePassword(session.userId(),hash,PasswordHasher.hash(next));}
}



