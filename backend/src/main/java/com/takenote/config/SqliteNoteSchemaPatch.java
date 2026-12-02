package com.takenote.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Hibernate ddl-auto=update often skips new columns on SQLite.
 * Ensure pin/sort columns exist before SampleDataLoader and requests run.
 */
@Component
@Profile("sqlite")
@Order(Ordered.HIGHEST_PRECEDENCE)
public class SqliteNoteSchemaPatch implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SqliteNoteSchemaPatch.class);

    private final JdbcTemplate jdbc;

    public SqliteNoteSchemaPatch(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        ensureColumn("is_pinned", "INTEGER NOT NULL DEFAULT 0");
        ensureColumn("sort_order", "INTEGER NOT NULL DEFAULT 0");
    }

    private void ensureColumn(String name, String ddlType) {
        Boolean exists = jdbc.query(
                "PRAGMA table_info(notes)",
                rs -> {
                    while (rs.next()) {
                        if (name.equalsIgnoreCase(rs.getString("name"))) {
                            return true;
                        }
                    }
                    return false;
                }
        );
        if (Boolean.TRUE.equals(exists)) {
            return;
        }
        log.info("Adding notes.{} for SQLite schema patch", name);
        jdbc.execute("ALTER TABLE notes ADD COLUMN " + name + " " + ddlType);
    }
}
