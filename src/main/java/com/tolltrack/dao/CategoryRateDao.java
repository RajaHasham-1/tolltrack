package com.tolltrack.dao;

import com.tolltrack.config.ConnectionFactory;
import com.tolltrack.model.TollRate;
import com.tolltrack.model.VehicleCategory;
import com.tolltrack.storage.CsvStore;
import java.util.*;

public final class CategoryRateDao {
    private static final String CAT_FILE = "vehicle_categories.csv";
    private static final String[] CAT_HEADER = {"category_id","name"};
    private static final String RATE_FILE = "toll_rates.csv";
    private static final String[] RATE_HEADER = {"rate_id","category_id","amount","last_updated_at"};
    private final CsvStore store;
    public CategoryRateDao(ConnectionFactory connections) { this.store = connections.store(); }

    public List<TollRate> findCurrentRates() {
        synchronized (store.lock()) {
            Map<Long, String> categories = new HashMap<>();
            for (String[] c : store.read(CAT_FILE, CAT_HEADER)) {
                categories.put(CsvStore.parseLong(CsvStore.get(c,0),0), CsvStore.get(c,1));
            }
            List<TollRate> out = new ArrayList<>();
            for (String[] r : store.read(RATE_FILE, RATE_HEADER)) {
                long catId = CsvStore.parseLong(CsvStore.get(r,1),0);
                String name = categories.get(catId);
                if (name == null) continue; // orphan guard
                out.add(new TollRate(CsvStore.parseLong(CsvStore.get(r,0),0),
                        new VehicleCategory(catId, name),
                        CsvStore.parseMoney(CsvStore.get(r,2)),
                        CsvStore.parseDateTime(CsvStore.get(r,3))));
            }
            out.sort(Comparator.comparing(tr -> tr.category().name().toLowerCase(Locale.ROOT)));
            return List.copyOf(out);
        }
    }
}
