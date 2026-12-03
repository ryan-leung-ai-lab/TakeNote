package com.takenote.service;

import com.takenote.dto.PageResponse;
import com.takenote.dto.SubjectDtos;
import com.takenote.entity.Subject;
import com.takenote.exception.BadRequestException;
import com.takenote.exception.ResourceNotFoundException;
import com.takenote.mapper.EntityMapper;
import com.takenote.repository.FlashcardRepository;
import com.takenote.repository.NoteRepository;
import com.takenote.repository.QuizRepository;
import com.takenote.repository.SubjectRepository;
import com.takenote.repository.ThemeRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

@Service
@Transactional
public class SubjectService {

    private final SubjectRepository subjectRepository;
    private final ThemeRepository themeRepository;
    private final NoteRepository noteRepository;
    private final FlashcardRepository flashcardRepository;
    private final QuizRepository quizRepository;
    private final EntityMapper mapper;

    public SubjectService(SubjectRepository subjectRepository,
                          ThemeRepository themeRepository,
                          NoteRepository noteRepository,
                          FlashcardRepository flashcardRepository,
                          QuizRepository quizRepository,
                          EntityMapper mapper) {
        this.subjectRepository = subjectRepository;
        this.themeRepository = themeRepository;
        this.noteRepository = noteRepository;
        this.flashcardRepository = flashcardRepository;
        this.quizRepository = quizRepository;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public PageResponse<SubjectDtos.SubjectResponse> list(Pageable pageable) {
        Page<SubjectDtos.SubjectResponse> page = subjectRepository.findAll(pageable)
                .map(this::enrich);
        return PageResponse.from(page);
    }

    @Transactional(readOnly = true)
    public List<SubjectDtos.SubjectResponse> dashboard() {
        return subjectRepository.findAll().stream()
                .map(this::enrich)
                .sorted(Comparator.comparing(
                        (SubjectDtos.SubjectResponse s) -> s.lastActivityAt() == null
                                ? Instant.EPOCH
                                : s.lastActivityAt()).reversed())
                .toList();
    }

    @Transactional(readOnly = true)
    public SubjectDtos.SubjectResponse get(Long id) {
        return enrich(findEntity(id));
    }

    public SubjectDtos.SubjectResponse create(SubjectDtos.SubjectRequest request) {
        Subject subject = Subject.builder()
                .name(request.name().trim())
                .description(request.description())
                .color(request.color())
                .icon(request.icon() == null || request.icon().isBlank() ? "book" : request.icon())
                .build();
        return enrich(subjectRepository.save(subject));
    }

    public SubjectDtos.SubjectResponse update(Long id, SubjectDtos.SubjectRequest request) {
        Subject subject = findEntity(id);
        subject.setName(request.name().trim());
        subject.setDescription(request.description());
        subject.setColor(request.color());
        if (request.icon() != null && !request.icon().isBlank()) {
            subject.setIcon(request.icon());
        }
        return enrich(subjectRepository.save(subject));
    }

    public void delete(Long id) {
        Subject subject = findEntity(id);
        long themeCount = themeRepository.countBySubjectId(id);
        if (themeCount > 0) {
            throw new BadRequestException("Cannot delete subject while it still has themes");
        }
        // Remove dependent rows first (SQLite FK / JPA orphan safety)
        quizRepository.findBySubjectId(id, org.springframework.data.domain.Pageable.unpaged())
                .forEach(quizRepository::delete);
        flashcardRepository.findBySubjectId(id, org.springframework.data.domain.Pageable.unpaged())
                .forEach(flashcardRepository::delete);
        noteRepository.findBySubjectId(id, org.springframework.data.domain.Pageable.unpaged())
                .forEach(noteRepository::delete);
        subjectRepository.delete(subject);
    }

    public Subject findEntity(Long id) {
        return subjectRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Subject", id));
    }

    private SubjectDtos.SubjectResponse enrich(Subject subject) {
        long notes = noteRepository.countBySubjectId(subject.getId());
        long cards = flashcardRepository.countBySubjectId(subject.getId());
        Instant noteActivity = noteRepository.findLatestUpdatedAtBySubjectId(subject.getId());
        Instant cardActivity = flashcardRepository.findLatestActivityBySubjectId(subject.getId());
        Instant last = Stream.of(noteActivity, cardActivity, subject.getUpdatedAt())
                .filter(t -> t != null)
                .max(Instant::compareTo)
                .orElse(subject.getUpdatedAt());
        return mapper.toSubjectResponse(subject, notes, cards, last);
    }
}
