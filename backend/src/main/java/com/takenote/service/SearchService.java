package com.takenote.service;

import com.takenote.dto.SearchDtos;
import com.takenote.exception.BadRequestException;
import com.takenote.mapper.EntityMapper;
import com.takenote.repository.FlashcardRepository;
import com.takenote.repository.NoteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class SearchService {

    private final NoteRepository noteRepository;
    private final FlashcardRepository flashcardRepository;
    private final EntityMapper mapper;

    public SearchService(NoteRepository noteRepository,
                         FlashcardRepository flashcardRepository,
                         EntityMapper mapper) {
        this.noteRepository = noteRepository;
        this.flashcardRepository = flashcardRepository;
        this.mapper = mapper;
    }

    public SearchDtos.SearchResult search(String query) {
        if (query == null || query.isBlank()) {
            throw new BadRequestException("Search query must not be blank");
        }
        String q = query.trim();
        var notes = noteRepository.search(q).stream().map(mapper::toNoteSummary).toList();
        var cards = flashcardRepository.search(q).stream().map(mapper::toFlashcardResponse).toList();
        return new SearchDtos.SearchResult(notes, cards);
    }
}
