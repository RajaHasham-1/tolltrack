package com.tolltrack.dao;

import com.tolltrack.config.ConnectionFactory;
import com.tolltrack.storage.CsvStore;
import com.tolltrack.storage.StorageException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

public final class AdminRateDao {
    private static final String CAT_FILE="vehicle_categories.csv"; private static final String[] CAT_HEADER={"category_id","name"};
    private static final String RATE_FILE="toll_rates.csv"; private static final String[] RATE_HEADER={"rate_id","category_id","amount","last_updated_at"};
    private static final String AUDIT_FILE="audit_logs.csv"; private static final String[] AUDIT_HEADER={"audit_id","actor_id","action","target_entity","details","occurred_at"};
    private final CsvStore store; public AdminRateDao(ConnectionFactory c){this.store=c.store();}

    public boolean categoryExists(String name) {
        String needle = name==null?"":name.trim();
        synchronized (store.lock()) { for (String[] r : store.read(CAT_FILE, CAT_HEADER)) if (r[1].equalsIgnoreCase(needle)) return true; }
        return false;
    }
    public void update(long categoryId,String name,BigDecimal before,BigDecimal after,long actor) {
        synchronized (store.lock()) {
            List<String[]> rates = store.read(RATE_FILE, RATE_HEADER);
            boolean found=false;
            for (String[] r : rates) {
                if (CsvStore.parseLong(r[1],-1)==categoryId) {
                    BigDecimal current = CsvStore.parseMoney(r[2]);
                    if (current.compareTo(before)!=0) throw new StorageException("The rate changed since the table was loaded. Refresh and try again.");
                    r[2] = after.toPlainString();
                    r[3] = LocalDateTime.now().toString();
                    found=true; break;
                }
            }
            if (!found) throw new StorageException("Rate record was not found. Refresh and try again.");
            store.write(RATE_FILE, RATE_HEADER, rates);
            audit(actor, "TOLL_RATE_CHANGED", categoryId, "Category="+name+"; before="+before.toPlainString()+"; after="+after.toPlainString());
        }
    }
    public long create(String name,BigDecimal amount,long actor) {
        synchronized (store.lock()) {
            if (categoryExists(name)) throw new StorageException("A vehicle category with that name already exists.");
            List<String[]> cats = store.read(CAT_FILE, CAT_HEADER);
            List<String[]> rates = store.read(RATE_FILE, RATE_HEADER);
            long catId = store.nextId("category_id");
            long rateId = store.nextId("rate_id");
            cats.add(new String[]{String.valueOf(catId), name});
            rates.add(new String[]{String.valueOf(rateId), String.valueOf(catId), amount.toPlainString(), LocalDateTime.now().toString()});
            store.write(CAT_FILE, CAT_HEADER, cats);
            store.write(RATE_FILE, RATE_HEADER, rates);
            audit(actor, "TOLL_CATEGORY_CREATED", catId, "Category="+name+"; initial rate="+amount.toPlainString());
            return catId;
        }
    }
    private void audit(long actor,String action,long category,String details) {
        List<String[]> rows = store.read(AUDIT_FILE, AUDIT_HEADER);
        long id = store.nextId("audit_id");
        rows.add(new String[]{String.valueOf(id), String.valueOf(actor), action, "vehicle_categories", "category_id="+category+"; "+details, LocalDateTime.now().toString()});
        store.write(AUDIT_FILE, AUDIT_HEADER, rows);
    }
}
