package com.takenote.service;

import com.takenote.dto.FlashcardDtos;
import com.takenote.dto.PageResponse;
import com.takenote.entity.Flashcard;
import com.takenote.entity.Note;
import com.takenote.entity.Subject;
import com.takenote.exception.ResourceNotFoundException;
import com.takenote.mapper.EntityMapper;
import com.takenote.repository.FlashcardRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;

@Service
@Transactional
public class FlashcardService {

    private final FlashcardRepository flashcardRepository;
    private final SubjectService subjectService;
    private final NoteService noteService;
    private final EntityMapper mapper;

    public FlashcardService(FlashcardRepository flashcardRepository,
                            SubjectService subjectService,
                            NoteService noteService,
                            EntityMapper mapper) {
        this.flashcardRepository = flashcardRepository;
        this.subjectService = subjectService;
        this.noteService = noteService;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public PageResponse<FlashcardDtos.FlashcardResponse> list(Long subjectId, Pageable pageable) {
        var page = subjectId != null
                ? flashcardRepository.findBySubjectId(subjectId, pageable)
                : flashcardRepository.findAll(pageable);
        return PageResponse.from(page.map(mapper::toFlashcardResponse));
    }

    @Transactional(readOnly = true)
    public FlashcardDtos.FlashcardResponse get(Long id) {
        return mapper.toFlashcardResponse(findEntity(id));
    }

    @Transactional(readOnly = true)
    public List<FlashcardDtos.FlashcardResponse> dueForReview(Long subjectId) {
        Instant now = Instant.now();
        List<Flashcard> due = subjectId != null
                ? flashcardRepository.findDueForReview(subjectId, now)
                : flashcardRepository.findAllDueForReview(now);
        return due.stream()
                .sorted(Comparator.comparing(
                        f -> f.getNextReviewAt() == null ? Instant.EPOCH : f.getNextReviewAt()))
                .map(mapper::toFlashcardResponse)
                .toList();
    }

    public FlashcardDtos.FlashcardResponse create(FlashcardDtos.FlashcardRequest request) {
        Subject subject = subjectService.findEntity(request.subjectId());
        Note note = null;
        if (request.noteId() != null) {
            note = noteService.findEntity(request.noteId());
        }
        int difficulty = request.difficulty() == null ? 3 : request.difficulty();
        Flashcard card = Flashcard.builder()
                .subject(subject)
                .note(note)
                .front(request.front())
                .back(request.back())
                .difficulty(difficulty)
                .nextReviewAt(Instant.now())
                .build();
        return mapper.toFlashcardResponse(flashcardRepository.save(card));
    }

    public FlashcardDtos.FlashcardResponse update(Long id, FlashcardDtos.FlashcardRequest request) {
        Flashcard card = findEntity(id);
        Subject subject = subjectService.findEntity(request.subjectId());
        card.setSubject(subject);
        card.setNote(request.noteId() != null ? noteService.findEntity(request.noteId()) : null);
        card.setFront(request.front());
        card.setBack(request.back());
        if (request.difficulty() != null) {
            card.setDifficulty(request.difficulty());
        }
        return mapper.toFlashcardResponse(flashcardRepository.save(card));
    }

    /**
     * Simple spaced-repetition: known → push next review further; don't know → review soon.
     */
    public FlashcardDtos.FlashcardResponse review(Long id, FlashcardDtos.ReviewRequest request) {
        Flashcard card = findEntity(id);
        Instant now = Instant.now();
        card.setLastReviewedAt(now);

        int difficulty = card.getDifficulty();
        if (Boolean.TRUE.equals(request.known())) {
            difficulty = Math.max(1, difficulty - 1);
            long days = switch (difficulty) {
                case 1 -> 7;
                case 2 -> 3;
                default -> 1;
            };
            card.setNextReviewAt(now.plus(days, ChronoUnit.DAYS));
        } else {
            difficulty = Math.min(5, difficulty + 1);
            card.setNextReviewAt(now.plus(10, ChronoUnit.MINUTES));
        }
        card.setDifficulty(difficulty);
        return mapper.toFlashcardResponse(flashcardRepository.save(card));
    }

    public void delete(Long id) {
        flashcardRepository.delete(findEntity(id));
    }

    public Flashcard findEntity(Long id) {
        return flashcardRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Flashcard", id));
    }
}
