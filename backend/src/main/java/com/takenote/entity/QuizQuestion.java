package com.takenote.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

@Entity
@Table(name = "quiz_questions", indexes = {
        @Index(name = "idx_quiz_question_quiz", columnList = "quiz_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuizQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "quiz_id", nullable = false)
    private Quiz quiz;

    @NotBlank
    @Column(nullable = false, columnDefinition = "TEXT")
    private String question;

    /** JSON array string of options, e.g. ["A","B","C","D"] or ["True","False"] */
    @NotBlank
    @Column(nullable = false, columnDefinition = "TEXT")
    private String options;

    @NotBlank
    @Size(max = 500)
    @Column(name = "correct_answer", nullable = false, length = 500)
    private String correctAnswer;

    @Size(max = 2000)
    @Column(length = 2000)
    private String explanation;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private QuestionType type;

    public enum QuestionType {
        MULTIPLE_CHOICE,
        TRUE_FALSE
    }
}
