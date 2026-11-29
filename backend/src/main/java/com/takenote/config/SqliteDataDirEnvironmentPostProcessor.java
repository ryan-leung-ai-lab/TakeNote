package com.takenote.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.ConfigurableEnvironment;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Creates {@code ./data} before Hikari/SQLite open the JDBC URL.
 * Runs without a profile check: {@code application.yml} profiles may not be
 * active yet when EnvironmentPostProcessors execute.
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
public class SqliteDataDirEnvironmentPostProcessor implements EnvironmentPostProcessor {

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        try {
            Files.createDirectories(Path.of("data").toAbsolutePath().normalize());
        } catch (IOException e) {
            throw new IllegalStateException("Failed to create SQLite data directory './data'", e);
        }
    }
}
