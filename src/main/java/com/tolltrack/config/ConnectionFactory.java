package com.tolltrack.config;

import com.tolltrack.storage.CsvStore;
import java.nio.file.Path;

/** Provides access to the app's CSV-backed data store. */
public final class ConnectionFactory {
    private final CsvStore store;
    public ConnectionFactory(AppConfig config) { this.store = new CsvStore(config.dataDir()); }
    public CsvStore store() { return store; }
    public Path dataDir() { return store.dir(); }
}
