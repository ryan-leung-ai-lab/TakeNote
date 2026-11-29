package com.takenote.dto;

import com.takenote.entity.QuizQuestion;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class QuizDtos {

    private QuizDtos() {}

    public record QuestionRequest(
            @NotBlank String question,
            @NotEmpty List<String> options,
            @NotBlank String correctAnswer,
            String explanation,
            @NotNull QuizQuestion.QuestionType type
    ) {}

    public record QuizRequest(
            @NotNull Long subjectId,
            @NotBlank @Size(max = 255) String title,
            @Size(max = 2000) String description,
            @Valid List<QuestionRequest> questions
    ) {}

    public record QuestionResponse(
            Long id,
            String question,
            List<String> options,
            String correctAnswer,
            String explanation,
            QuizQuestion.QuestionType type
    ) {}

    public record QuizResponse(
            Long id,
            Long subjectId,
            String subjectName,
            String title,
            String description,
            Instant createdAt,
            List<QuestionResponse> questions
    ) {}

    public record QuizSummary(
            Long id,
            Long subjectId,
            String title,
            String description,
            int questionCount,
            Instant createdAt
    ) {}

    public record QuizAttemptRequest(
            /** Map of questionId -> selected answer */
            @NotEmpty Map<Long, String> answers
    ) {}

    public record QuestionResult(
            Long questionId,
            String selectedAnswer,
            String correctAnswer,
            boolean correct,
            String explanation
    ) {}

    public record QuizAttemptResult(
            Long quizId,
            int total,
            int correct,
            double scorePercent,
            List<QuestionResult> results
    ) {}
}
