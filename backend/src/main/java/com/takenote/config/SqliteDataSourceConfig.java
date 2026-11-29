package com.takenote.config;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import javax.sql.DataSource;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Builds the SQLite DataSource only after ensuring the parent directory exists.
 * Fixes Windows startup when {@code ./data} is missing (Hikari opens the DB immediately).
 */
@Configuration
@Profile("sqlite")
public class SqliteDataSourceConfig {

    @Bean
    @ConfigurationProperties("spring.datasource.hikari")
    public DataSource dataSource(DataSourceProperties properties) throws IOException {
        Path dbPath = resolveSqliteFile(properties.determineUrl());
        if (dbPath.getParent() != null) {
            Files.createDirectories(dbPath.getParent());
        }
        return properties.initializeDataSourceBuilder()
                .type(HikariDataSource.class)
                .build();
    }

    static Path resolveSqliteFile(String jdbcUrl) {
        String path = jdbcUrl == null ? "data/takenote.db" : jdbcUrl;
        if (path.startsWith("jdbc:sqlite:")) {
            path = path.substring("jdbc:sqlite:".length());
        }
        // strip optional "//" form
        if (path.startsWith("//")) {
            path = path.substring(2);
        }
        return Path.of(path).toAbsolutePath().normalize();
    }
}
