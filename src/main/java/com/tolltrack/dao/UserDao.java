package com.tolltrack.dao;

import com.tolltrack.config.ConnectionFactory;
import com.tolltrack.model.Role;
import com.tolltrack.model.StoredUser;
import com.tolltrack.storage.CsvStore;
import java.util.Optional;

public final class UserDao {
    private static final String FILE = "users.csv";
    private static final String[] HEADER = {"user_id","username","password_hash","full_name","role","active"};
    private final CsvStore store;
    public UserDao(ConnectionFactory connections) { this.store = connections.store(); }

    public Optional<StoredUser> findByUsername(String username) {
        String needle = username == null ? "" : username.trim();
        synchronized (store.lock()) {
            for (String[] r : store.read(FILE, HEADER)) {
                if (needle.equalsIgnoreCase(CsvStore.get(r,1))) {
                    return Optional.of(map(r));
                }
            }
        }
        return Optional.empty();
    }

    public Optional<StoredUser> findById(long userId) {
        synchronized (store.lock()) {
            for (String[] r : store.read(FILE, HEADER)) {
                if (CsvStore.parseLong(CsvStore.get(r,0), -1) == userId) return Optional.of(map(r));
            }
        }
        return Optional.empty();
    }

    private static StoredUser map(String[] r) {
        return new StoredUser(CsvStore.parseLong(r[0],0), CsvStore.get(r,1), CsvStore.get(r,2), CsvStore.get(r,3),
                Role.valueOf(CsvStore.get(r,4)), CsvStore.parseBool(CsvStore.get(r,5)));
    }
}
