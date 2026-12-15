package com.tolltrack.service;

import com.tolltrack.config.ConnectionFactory;
import com.tolltrack.model.DatabaseStatus;
import com.tolltrack.storage.StorageException;
import java.nio.file.Files;

public final class DatabaseTestService {
    private final ConnectionFactory connections;
    public DatabaseTestService(ConnectionFactory connections) { this.connections = connections; }
    public DatabaseStatus check() {
        try {
            // Ensure data directory is accessible; seed is handled separately.
            if (!Files.exists(connections.dataDir())) Files.createDirectories(connections.dataDir());
            // A lightweight read to confirm storage is readable.
            connections.store().read("users.csv", new String[]{"user_id","username","password_hash","full_name","role","active"});
            return DatabaseStatus.success(connections.dataDir().toAbsolutePath().toString());
        } catch (Exception ex) {
            String msg = ex instanceof StorageException ? ex.getMessage() : "Cannot access data files. Check the data folder permissions.";
            return DatabaseStatus.unavailable(msg);
        }
    }
}
