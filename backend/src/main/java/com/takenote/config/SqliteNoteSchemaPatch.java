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

import java.util.List;
import java.util.Map;

/**
 * Safety net after startup: pin/sort columns and any leftover null theme_id rows.
 * Primary theme migration runs earlier in {@link SqliteThemeSchemaMigrator}.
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
        jdbc.execute("PRAGMA busy_timeout = 30000");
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
        log.info("Backfilling remaining notes.theme_id for {} topics", missing);

        // Load IDs first — never nest updates inside an open ResultSet (SQLite lock on Windows).
        List<Long> subjectIds = jdbc.query(
                "SELECT id FROM subjects",
                (rs, rowNum) -> rs.getLong(1)
        );

        for (Long subjectId : subjectIds) {
            Long themeId = jdbc.query(
                    "SELECT id FROM themes WHERE subject_id = ? AND LOWER(name) = 'general' LIMIT 1",
                    rs -> rs.next() ? rs.getLong(1) : null,
                    subjectId
            );
            if (themeId == null) {
                jdbc.update(
                        "INSERT INTO themes (subject_id, name, description, sort_order, created_at, updated_at) "
                                + "VALUES (?, 'General', 'Default theme', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)",
                        subjectId
                );
                themeId = jdbc.query(
                        "SELECT id FROM themes WHERE subject_id = ? AND LOWER(name) = 'general' LIMIT 1",
                        rs -> rs.next() ? rs.getLong(1) : null,
                        subjectId
                );
            }
            if (themeId != null) {
                jdbc.update(
                        "UPDATE notes SET theme_id = ? WHERE subject_id = ? AND theme_id IS NULL",
                        themeId,
                        subjectId
                );
            }
        }
    }

    private void ensureColumn(String table, String name, String ddlType) {
        if (columnExists(table, name)) {
            return;
        }
        log.info("Adding {}.{} for SQLite schema patch", table, name);
        jdbc.execute("ALTER TABLE " + table + " ADD COLUMN " + name + " " + ddlType);
    }

    private boolean columnExists(String table, String name) {
        List<Map<String, Object>> cols = jdbc.queryForList("PRAGMA table_info(" + table + ")");
        for (Map<String, Object> col : cols) {
            Object n = col.get("name");
            if (n != null && name.equalsIgnoreCase(String.valueOf(n))) {
                return true;
            }
        }
        return false;
    }
}
