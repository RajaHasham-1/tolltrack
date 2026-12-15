package com.tolltrack.storage;

import com.tolltrack.util.PasswordHasher;
import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Ensures CSV data files exist. On first run creates an empty schema and a default admin
 * account (username: admin) so the app is usable without SQL setup.
 * The default password is "123456789123" (meets the 12-char policy) and is stored only as a PBKDF2 hash.
 */
public final class DataBootstrap {
    private final CsvStore store;
    public DataBootstrap(CsvStore store) { this.store = store; }

    public void ensure() {
        synchronized (store.lock()) {
            try { Files.createDirectories(store.dir()); } catch (IOException e) { throw new StorageException("Cannot create data directory.", e); }
            ensureFile("users.csv", new String[]{"user_id","username","password_hash","full_name","role","active"});
            ensureFile("vehicle_categories.csv", new String[]{"category_id","name"});
            ensureFile("toll_rates.csv", new String[]{"rate_id","category_id","amount","last_updated_at"});
            ensureFile("shift_sessions.csv", new String[]{"shift_id","operator_id","started_at","ended_at","status"});
            ensureFile("transactions.csv", new String[]{"transaction_id","vehicle_registration","category_id","occurred_at","toll_fee","payment_mode","operator_id","shift_id"});
            ensureFile("shift_summaries.csv", new String[]{"summary_id","shift_id","total_vehicles","total_revenue","expected_cash","physical_cash","discrepancy","reconciliation_status","created_at"});
            ensureFile("audit_logs.csv", new String[]{"audit_id","actor_id","action","target_entity","details","occurred_at"});
            ensureFile("counters.csv", new String[]{"key","value"});

            List<String[]> users = store.read("users.csv", new String[]{"user_id","username","password_hash","full_name","role","active"});
            if (users.isEmpty()) {
                // Default admin for local/offline use. Password: 123456789123
                String hash = PasswordHasher.hash("123456789123".toCharArray());
                users.add(new String[]{"1","admin",hash,"TollTrack Administrator","ADMIN","true"});
                store.write("users.csv", new String[]{"user_id","username","password_hash","full_name","role","active"}, users);
                // counters
                store.write("counters.csv", new String[]{"key","value"}, new ArrayList<>(List.of(
                        new String[]{"user_id","1"}, new String[]{"audit_id","1"}
                )));
                List<String[]> audit = store.read("audit_logs.csv", new String[]{"audit_id","actor_id","action","target_entity","details","occurred_at"});
                audit.add(new String[]{"1","1","SYSTEM_BOOTSTRAP","users","Default admin account created on first run.","" + LocalDateTime.now()});
                store.write("audit_logs.csv", new String[]{"audit_id","actor_id","action","target_entity","details","occurred_at"}, audit);

                // Seed a few default categories/rates so the app is immediately usable.
                List<String[]> cats = new ArrayList<>();
                cats.add(new String[]{"1","Car"});
                cats.add(new String[]{"2","Bus"});
                cats.add(new String[]{"3","Truck"});
                store.write("vehicle_categories.csv", new String[]{"category_id","name"}, cats);
                String now = LocalDateTime.now().toString();
                List<String[]> rates = new ArrayList<>();
                rates.add(new String[]{"1","1","50.00", now});
                rates.add(new String[]{"2","2","100.00", now});
                rates.add(new String[]{"3","3","150.00", now});
                store.write("toll_rates.csv", new String[]{"rate_id","category_id","amount","last_updated_at"}, rates);
                // update counters for seeded ids
                List<String[]> counters = store.read("counters.csv", new String[]{"key","value"});
                upsertCounter(counters, "category_id", 3); upsertCounter(counters, "rate_id", 3);
                store.write("counters.csv", new String[]{"key","value"}, counters);
            }
        }
    }

    private void ensureFile(String name, String[] header) {
        Path f = store.file(name);
        if (!Files.exists(f)) store.write(name, header, Collections.emptyList());
    }
    private void upsertCounter(List<String[]> counters, String key, long value) {
        for (String[] r : counters) { if (key.equals(r[0])) { r[1]=String.valueOf(Math.max(CsvStore.parseLong(r[1],0), value)); return; } }
        counters.add(new String[]{key, String.valueOf(value)});
    }
}
