package com.takenote.config;

import jakarta.annotation.PostConstruct;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Ensures the SQLite data directory exists before the datasource starts.
 */
@Configuration
@Profile("sqlite")
public class SqliteConfig {

    @PostConstruct
    public void ensureDataDir() throws IOException {
        Files.createDirectories(Path.of("data"));
    }
}
