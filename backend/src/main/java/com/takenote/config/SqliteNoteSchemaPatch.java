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
 * Hibernate ddl-auto=update often skips new columns/tables on SQLite.
 * Ensure pin/sort/theme columns exist and backfill theme_id before SampleDataLoader.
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
        ensureColumn("notes", "is_pinned", "INTEGER NOT NULL DEFAULT 0");
        ensureColumn("notes", "sort_order", "INTEGER NOT NULL DEFAULT 0");
        ensureThemesTable();
        ensureColumn("notes", "theme_id", "INTEGER");
        backfillThemeIds();
    }

    private void ensureThemesTable() {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name='themes'",
                Integer.class
        );
        if (count != null && count > 0) {
            return;
        }
        log.info("Creating themes table for SQLite schema patch");
        jdbc.execute("""
                CREATE TABLE themes (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    subject_id INTEGER NOT NULL,
                    name VARCHAR(120) NOT NULL,
                    description VARCHAR(1000),
                    sort_order INTEGER NOT NULL DEFAULT 0,
                    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
                )
                """);
        jdbc.execute("CREATE INDEX IF NOT EXISTS idx_theme_subject ON themes(subject_id)");
    }

    private void backfillThemeIds() {
        if (!columnExists("notes", "theme_id")) {
            return;
        }
        Integer missing = jdbc.queryForObject(
                "SELECT COUNT(*) FROM notes WHERE theme_id IS NULL",
                Integer.class
        );
        if (missing == null || missing == 0) {
            return;
        }
        log.info("Backfilling notes.theme_id for {} topics", missing);
        jdbc.query("SELECT id, name FROM subjects", rs -> {
            while (rs.next()) {
                long subjectId = rs.getLong("id");
                Long themeId = jdbc.query(
                        "SELECT id FROM themes WHERE subject_id = ? AND LOWER(name) = 'general' LIMIT 1",
                        (themeRs) -> themeRs.next() ? themeRs.getLong("id") : null,
                        subjectId
                );
                if (themeId == null) {
                    jdbc.update(
                            "INSERT INTO themes (subject_id, name, description, sort_order, created_at, updated_at) VALUES (?, 'General', 'Default theme', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)",
                            subjectId
                    );
                    themeId = jdbc.queryForObject(
                            "SELECT id FROM themes WHERE subject_id = ? AND LOWER(name) = 'general' LIMIT 1",
                            Long.class,
                            subjectId
                    );
                }
                jdbc.update("UPDATE notes SET theme_id = ? WHERE subject_id = ? AND theme_id IS NULL", themeId, subjectId);
            }
            return null;
        });
    }

    private void ensureColumn(String table, String name, String ddlType) {
        if (columnExists(table, name)) {
            return;
        }
        log.info("Adding {}.{} for SQLite schema patch", table, name);
        jdbc.execute("ALTER TABLE " + table + " ADD COLUMN " + name + " " + ddlType);
    }

    private boolean columnExists(String table, String name) {
        Boolean exists = jdbc.query(
                "PRAGMA table_info(" + table + ")",
                rs -> {
                    while (rs.next()) {
                        if (name.equalsIgnoreCase(rs.getString("name"))) {
                            return true;
                        }
                    }
                    return false;
                }
        );
        return Boolean.TRUE.equals(exists);
    }
}
