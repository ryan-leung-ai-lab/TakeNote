package com.takenote.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Migrates existing SQLite DBs to Subject → Theme → Topic before Hibernate DDL runs.
 * SQLite cannot {@code ADD COLUMN … NOT NULL} without a non-null default, so we add
 * nullable {@code theme_id}, backfill General themes, then let the app require themes.
 */
final class SqliteThemeSchemaMigrator {

    private static final Logger log = LoggerFactory.getLogger(SqliteThemeSchemaMigrator.class);

    private SqliteThemeSchemaMigrator() {}

    static void migrate(Connection conn) throws SQLException {
        conn.setAutoCommit(true);
        try (Statement pragma = conn.createStatement()) {
            pragma.execute("PRAGMA busy_timeout = 30000");
            pragma.execute("PRAGMA foreign_keys = OFF");
        }

        ensureThemesTable(conn);
        ensureThemeIdColumn(conn);
        backfillThemeIds(conn);
        ensureThemeIndex(conn);
    }

    private static void ensureThemesTable(Connection conn) throws SQLException {
        if (tableExists(conn, "themes")) {
            return;
        }
        log.info("Creating themes table (pre-Hibernate SQLite migration)");
        try (Statement st = conn.createStatement()) {
            st.execute("""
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
            st.execute("CREATE INDEX IF NOT EXISTS idx_theme_subject ON themes(subject_id)");
        }
    }

    private static void ensureThemeIdColumn(Connection conn) throws SQLException {
        if (!tableExists(conn, "notes") || columnExists(conn, "notes", "theme_id")) {
            return;
        }
        log.info("Adding nullable notes.theme_id (pre-Hibernate SQLite migration)");
        try (Statement st = conn.createStatement()) {
            st.execute("ALTER TABLE notes ADD COLUMN theme_id INTEGER");
        }
    }

    private static void ensureThemeIndex(Connection conn) throws SQLException {
        if (!columnExists(conn, "notes", "theme_id")) {
            return;
        }
        try (Statement st = conn.createStatement()) {
            st.execute("CREATE INDEX IF NOT EXISTS idx_note_theme ON notes(theme_id)");
        }
    }

    private static void backfillThemeIds(Connection conn) throws SQLException {
        if (!columnExists(conn, "notes", "theme_id") || !tableExists(conn, "subjects")) {
            return;
        }

        int missing;
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM notes WHERE theme_id IS NULL")) {
            missing = rs.next() ? rs.getInt(1) : 0;
        }
        if (missing == 0) {
            return;
        }
        log.info("Backfilling notes.theme_id for {} topics", missing);

        // Load IDs first — never nest writes inside an open ResultSet (SQLite lock on Windows).
        List<Long> subjectIds = new ArrayList<>();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT id FROM subjects")) {
            while (rs.next()) {
                subjectIds.add(rs.getLong(1));
            }
        }

        for (Long subjectId : subjectIds) {
            Long themeId = findGeneralThemeId(conn, subjectId);
            if (themeId == null) {
                try (PreparedStatement insert = conn.prepareStatement(
                        "INSERT INTO themes (subject_id, name, description, sort_order, created_at, updated_at) "
                                + "VALUES (?, 'General', 'Default theme', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)")) {
                    insert.setLong(1, subjectId);
                    insert.executeUpdate();
                }
                themeId = findGeneralThemeId(conn, subjectId);
            }
            if (themeId == null) {
                throw new SQLException("Failed to create General theme for subject " + subjectId);
            }
            try (PreparedStatement update = conn.prepareStatement(
                    "UPDATE notes SET theme_id = ? WHERE subject_id = ? AND theme_id IS NULL")) {
                update.setLong(1, themeId);
                update.setLong(2, subjectId);
                update.executeUpdate();
            }
        }
    }

    private static Long findGeneralThemeId(Connection conn, long subjectId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT id FROM themes WHERE subject_id = ? AND LOWER(name) = 'general' LIMIT 1")) {
            ps.setLong(1, subjectId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : null;
            }
        }
    }

    private static boolean tableExists(Connection conn, String table) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name=?")) {
            ps.setString(1, table);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private static boolean columnExists(Connection conn, String table, String column) throws SQLException {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("PRAGMA table_info(" + table + ")")) {
            while (rs.next()) {
                if (column.equalsIgnoreCase(rs.getString("name"))) {
                    return true;
                }
            }
            return false;
        }
    }
}
