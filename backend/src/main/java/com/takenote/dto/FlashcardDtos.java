package com.takenote.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public final class FlashcardDtos {

    private FlashcardDtos() {}

    public record FlashcardRequest(
            @NotNull Long subjectId,
            Long noteId,
            @NotBlank String front,
            @NotBlank String back,
            @Min(1) @Max(5) Integer difficulty
    ) {}

    public record FlashcardResponse(
            Long id,
            Long subjectId,
            Long noteId,
            String front,
            String back,
            int difficulty,
            Instant lastReviewedAt,
            Instant nextReviewAt,
            Instant createdAt
    ) {}

    public record ReviewRequest(
            /** true = know (easier / later), false = don't know (sooner) */
            @NotNull Boolean known
    ) {}
}
