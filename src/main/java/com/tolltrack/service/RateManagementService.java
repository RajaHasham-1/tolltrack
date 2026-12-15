package com.tolltrack.service;

import com.tolltrack.dao.AdminRateDao;
import com.tolltrack.model.*;
import com.tolltrack.util.RateValidator;
import java.math.BigDecimal;
import java.util.List;

public final class RateManagementService {
 private final SessionStore sessions;private final AdminRateDao dao;private final TollRateService reader;
 public RateManagementService(SessionStore s,AdminRateDao d,TollRateService r){sessions=s;dao=d;reader=r;}
 public List<TollRate> list(){requireAdmin();return reader.currentRates();}
 public void update(long categoryId,String name,BigDecimal before,BigDecimal amount){var actor=requireAdmin();var valid=RateValidator.validate(name,amount);if(before==null)throw new IllegalArgumentException("Current rate was not loaded. Refresh the table.");if(before.compareTo(valid.amount())==0)return;dao.update(categoryId,valid.name(),before,valid.amount(),actor.userId());}
 public void create(String name,BigDecimal amount){var actor=requireAdmin();var valid=RateValidator.validate(name,amount);if(dao.categoryExists(valid.name()))throw new IllegalArgumentException("A vehicle category with that name already exists.");dao.create(valid.name(),valid.amount(),actor.userId());}
 private AuthenticatedSession requireAdmin(){var s=sessions.current().orElseThrow(()->new SecurityException("Sign in is required."));if(s.role()!=Role.ADMIN)throw new SecurityException("Administrator access is required.");return s;}
}



