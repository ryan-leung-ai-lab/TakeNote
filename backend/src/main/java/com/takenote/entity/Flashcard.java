package com.takenote.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(name = "flashcards", indexes = {
        @Index(name = "idx_flashcard_subject", columnList = "subject_id"),
        @Index(name = "idx_flashcard_note", columnList = "note_id"),
        @Index(name = "idx_flashcard_next_review", columnList = "next_review_at")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Flashcard {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "note_id")
    private Note note;

    @NotBlank
    @Column(nullable = false, columnDefinition = "TEXT")
    private String front;

    @NotBlank
    @Column(nullable = false, columnDefinition = "TEXT")
    private String back;

    @Min(1)
    @Max(5)
    @Column(nullable = false)
    @Builder.Default
    private int difficulty = 3;

    @Column(name = "last_reviewed_at")
    private Instant lastReviewedAt;

    @Column(name = "next_review_at")
    private Instant nextReviewAt;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;
}
