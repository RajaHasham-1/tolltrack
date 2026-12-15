package com.tolltrack.dao;

import com.tolltrack.config.ConnectionFactory;
import com.tolltrack.storage.CsvStore;
import com.tolltrack.storage.StorageException;
import java.time.LocalDateTime;
import java.util.*;

public final class ShiftDao {
    private static final String FILE = "shift_sessions.csv";
    private static final String[] HEADER = {"shift_id","operator_id","started_at","ended_at","status"};
    private final CsvStore store;
    public ShiftDao(ConnectionFactory connections) { this.store = connections.store(); }

    public long getOrCreateActiveShift(long operatorId) {
        synchronized (store.lock()) {
            // verify operator exists and is active (UserDao reads under same lock discipline is not shared,
            // but file-level check is sufficient for this single-user desktop app; we still validate via users.csv)
            List<String[]> users = store.read("users.csv", new String[]{"user_id","username","password_hash","full_name","role","active"});
            boolean ok = false;
            for (String[] u : users) {
                if (CsvStore.parseLong(CsvStore.get(u,0),-1)==operatorId && "OPERATOR".equals(CsvStore.get(u,4)) && CsvStore.parseBool(CsvStore.get(u,5))) { ok=true; break; }
            }
            if (!ok) throw new StorageException("Operator account is no longer active.");

            List<String[]> rows = store.read(FILE, HEADER);
            for (String[] r : rows) {
                if (CsvStore.parseLong(CsvStore.get(r,1),-1)==operatorId && "ACTIVE".equals(CsvStore.get(r,4))) {
                    return CsvStore.parseLong(CsvStore.get(r,0),0);
                }
            }
            long id = store.nextId("shift_id");
            String[] row = {String.valueOf(id), String.valueOf(operatorId), LocalDateTime.now().toString(), "", "ACTIVE"};
            rows.add(row);
            store.write(FILE, HEADER, rows);
            return id;
        }
    }

    public Optional<String[]> findActiveByOperator(long operatorId) {
        synchronized (store.lock()) {
            for (String[] r : store.read(FILE, HEADER)) {
                if (CsvStore.parseLong(CsvStore.get(r,1),-1)==operatorId && "ACTIVE".equals(CsvStore.get(r,4))) return Optional.of(r);
            }
        }
        return Optional.empty();
    }
}
