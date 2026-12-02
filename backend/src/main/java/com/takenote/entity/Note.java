package com.takenote.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

/**
 * Leaf study unit (Topic) under Subject → Theme → Topic.
 * Persisted as {@code notes} for compatibility; UI calls these Topics.
 */
@Entity
@Table(name = "notes", indexes = {
        @Index(name = "idx_note_subject", columnList = "subject_id"),
        @Index(name = "idx_note_theme", columnList = "theme_id"),
        @Index(name = "idx_note_favorite", columnList = "is_favorite"),
        @Index(name = "idx_note_pinned", columnList = "is_pinned"),
        @Index(name = "idx_note_title", columnList = "title")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Note {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    /**
     * Theme this topic belongs to (Subject → Theme → Topic).
     * Nullable in schema so existing SQLite DBs can ALTER-add the column, then backfill.
     * Create/update paths always set a theme.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "theme_id")
    private Theme theme;

    @NotBlank
    @Size(max = 255)
    @Column(nullable = false, length = 255)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    /** Comma-separated or JSON array string of tags */
    @Size(max = 2000)
    @Column(length = 2000)
    private String tags;

    @Column(name = "is_favorite", nullable = false)
    @Builder.Default
    private boolean isFavorite = false;

    /** Pinned topics float to the top within a theme (separate from favorite). */
    @Column(name = "is_pinned", nullable = false)
    @Builder.Default
    private boolean pinned = false;

    /** Manual order within a theme (lower = earlier). */
    @Column(name = "sort_order", nullable = false)
    @Builder.Default
    private int sortOrder = 0;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;
}
