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
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Builds the SQLite DataSource only after ensuring the parent directory exists
 * and applying the theme/topic schema patch (must run before Hibernate DDL).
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
        // Migrate on a dedicated connection BEFORE Hikari starts, so
        // @ConfigurationProperties can still bind (pool not sealed yet).
        migrateBeforePool(properties.determineUrl());
        return properties.initializeDataSourceBuilder()
                .type(HikariDataSource.class)
                .build();
    }

    private static void migrateBeforePool(String jdbcUrl) {
        String url = jdbcUrl == null || jdbcUrl.isBlank() ? "jdbc:sqlite:./data/takenote.db" : jdbcUrl;
        try (Connection conn = DriverManager.getConnection(url);
             Statement st = conn.createStatement()) {
            st.execute("PRAGMA busy_timeout = 30000");
            SqliteThemeSchemaMigrator.migrate(conn);
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to migrate SQLite schema for themes/topics", e);
        }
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
        int query = path.indexOf('?');
        if (query >= 0) {
            path = path.substring(0, query);
        }
        return Path.of(path).toAbsolutePath().normalize();
    }
}
