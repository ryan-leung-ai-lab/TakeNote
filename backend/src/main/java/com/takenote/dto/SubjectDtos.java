package com.takenote.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class SubjectDtos {

    private SubjectDtos() {}

    public record SubjectRequest(
            @NotBlank @Size(max = 120) String name,
            @Size(max = 1000) String description,
            @NotBlank @Pattern(regexp = "^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{3})$") String color,
            @Size(max = 64) String icon
    ) {}

    public record SubjectResponse(
            Long id,
            String name,
            String description,
            String color,
            String icon,
            Instant createdAt,
            Instant updatedAt,
            long noteCount,
            long flashcardCount,
            Instant lastActivityAt
    ) {}

    public record SubjectSummary(
            Long id,
            String name,
            String color,
            String icon
    ) {}
}
