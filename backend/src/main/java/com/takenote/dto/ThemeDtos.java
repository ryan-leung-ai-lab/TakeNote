package com.takenote.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class ThemeDtos {

    private ThemeDtos() {}

    public record ThemeRequest(
            @NotNull Long subjectId,
            @NotBlank @Size(max = 120) String name,
            @Size(max = 1000) String description,
            Integer sortOrder
    ) {}

    public record ThemeResponse(
            Long id,
            Long subjectId,
            String subjectName,
            String name,
            String description,
            int sortOrder,
            long topicCount,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record ThemeSummary(
            Long id,
            Long subjectId,
            String name,
            int sortOrder,
            long topicCount
    ) {}
}
