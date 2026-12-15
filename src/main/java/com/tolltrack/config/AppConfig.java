package com.tolltrack.config;

import java.nio.file.Path;

/** Resolves local file-storage settings. */
public record AppConfig(Path dataDir) {
    public static AppConfig load() {
        String fromEnv = System.getenv("TOLLTRACK_DATA_DIR");
        if (fromEnv != null && !fromEnv.isBlank()) return new AppConfig(Path.of(fromEnv.trim()));
        // Default to ./data next to the working directory.
        return new AppConfig(Path.of("data"));
    }
}
