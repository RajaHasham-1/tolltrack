package com.tolltrack.service;

import com.tolltrack.dao.CategoryRateDao;
import com.tolltrack.model.TollRate;
import java.util.List;

public final class TollRateService {
    private final CategoryRateDao rates;
    public TollRateService(CategoryRateDao rates) { this.rates = rates; }
    public List<TollRate> currentRates() { return rates.findCurrentRates(); }
}

