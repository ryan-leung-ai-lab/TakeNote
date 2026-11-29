package com.takenote.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Marker for the sqlite profile. Directory creation is handled by
 * {@link SqliteDataDirEnvironmentPostProcessor} so Hikari can open the DB.
 */
@Configuration
@Profile("sqlite")
public class SqliteConfig {
}
