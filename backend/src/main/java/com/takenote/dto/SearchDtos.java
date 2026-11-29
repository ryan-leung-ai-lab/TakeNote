package com.takenote.dto;

import java.util.List;

public final class SearchDtos {

    private SearchDtos() {}

    public record SearchResult(
            List<NoteDtos.NoteSummary> notes,
            List<FlashcardDtos.FlashcardResponse> flashcards
    ) {}
}
