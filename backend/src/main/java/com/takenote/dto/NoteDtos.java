package com.takenote.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class NoteDtos {

    private NoteDtos() {}

    /** Topic create/update. Prefer themeId; subjectId kept for backward-compatible clients. */
    public record NoteRequest(
            Long subjectId,
            Long themeId,
            @NotBlank @Size(max = 255) String title,
            @NotBlank String content,
            List<String> tags,
            Boolean isFavorite,
            Boolean isPinned,
            Integer sortOrder
    ) {}

    public record NoteResponse(
            Long id,
            Long subjectId,
            String subjectName,
            Long themeId,
            String themeName,
            String title,
            String content,
            List<String> tags,
            boolean isFavorite,
            boolean isPinned,
            int sortOrder,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record NoteSummary(
            Long id,
            Long subjectId,
            Long themeId,
            String themeName,
            String title,
            List<String> tags,
            boolean isFavorite,
            boolean isPinned,
            int sortOrder,
            Instant updatedAt
    ) {}

    public record ReorderRequest(
            @NotNull Long themeId,
            @NotEmpty List<Long> orderedIds
    ) {}
}
