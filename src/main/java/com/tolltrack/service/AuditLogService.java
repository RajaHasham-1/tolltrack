package com.tolltrack.service;

import com.tolltrack.dao.AuditLogDao;
import com.tolltrack.model.*;
import java.util.List;

public final class AuditLogService {
 private final SessionStore sessions;private final AuditLogDao dao;public AuditLogService(SessionStore s,AuditLogDao d){sessions=s;dao=d;}
 public List<AuditEntry> search(AuditFilter f){requireAdmin();if(f.from()!=null&&f.through()!=null&&f.from().isAfter(f.through()))throw new IllegalArgumentException("Start date must be on or before end date.");return dao.search(f);}
 public List<String> actions(){requireAdmin();return dao.actions();}
 public List<OperatorOption> actors(){requireAdmin();return dao.actors();}
 public void record(Long actor,String action,String target,String details){dao.record(actor,action,target,details);}
 private AuthenticatedSession requireAdmin(){var s=sessions.current().orElseThrow(()->new SecurityException("Sign in is required."));if(s.role()!=Role.ADMIN)throw new SecurityException("Administrator access is required.");return s;}
}



