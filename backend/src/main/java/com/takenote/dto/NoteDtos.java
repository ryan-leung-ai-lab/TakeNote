package com.takenote.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class NoteDtos {

    private NoteDtos() {}

    public record NoteRequest(
            @NotNull Long subjectId,
            @NotBlank @Size(max = 255) String title,
            @NotBlank String content,
            List<String> tags,
            Boolean isFavorite
    ) {}

    public record NoteResponse(
            Long id,
            Long subjectId,
            String subjectName,
            String title,
            String content,
            List<String> tags,
            boolean isFavorite,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record NoteSummary(
            Long id,
            Long subjectId,
            String title,
            List<String> tags,
            boolean isFavorite,
            Instant updatedAt
    ) {}
}
