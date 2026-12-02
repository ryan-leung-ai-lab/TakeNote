package com.takenote.service;

import com.takenote.dto.NoteDtos;
import com.takenote.dto.PageResponse;
import com.takenote.entity.Note;
import com.takenote.entity.Subject;
import com.takenote.exception.BadRequestException;
import com.takenote.exception.ResourceNotFoundException;
import com.takenote.mapper.EntityMapper;
import com.takenote.repository.NoteRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional
public class NoteService {

    private static final Sort TOPIC_SORT = Sort.by(
            Sort.Order.desc("pinned"),
            Sort.Order.asc("sortOrder"),
            Sort.Order.asc("title")
    );

    private final NoteRepository noteRepository;
    private final SubjectService subjectService;
    private final EntityMapper mapper;

    public NoteService(NoteRepository noteRepository, SubjectService subjectService, EntityMapper mapper) {
        this.noteRepository = noteRepository;
        this.subjectService = subjectService;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public PageResponse<NoteDtos.NoteResponse> list(Long subjectId, Boolean favorite, Pageable pageable) {
        Pageable sorted = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), TOPIC_SORT);
        Page<Note> page;
        if (Boolean.TRUE.equals(favorite)) {
            page = noteRepository.findByIsFavoriteTrue(sorted);
        } else if (subjectId != null) {
            page = noteRepository.findBySubjectId(subjectId, sorted);
        } else {
            page = noteRepository.findAll(sorted);
        }
        return PageResponse.from(page.map(mapper::toNoteResponse));
    }

    @Transactional(readOnly = true)
    public NoteDtos.NoteResponse get(Long id) {
        return mapper.toNoteResponse(findEntity(id));
    }

    public NoteDtos.NoteResponse create(NoteDtos.NoteRequest request) {
        Subject subject = subjectService.findEntity(request.subjectId());
        int nextOrder = request.sortOrder() != null
                ? request.sortOrder()
                : nextSortOrder(subject.getId());
        Note note = Note.builder()
                .subject(subject)
                .title(request.title().trim())
                .content(request.content())
                .tags(mapper.tagsToStorage(request.tags()))
                .isFavorite(Boolean.TRUE.equals(request.isFavorite()))
                .pinned(Boolean.TRUE.equals(request.isPinned()))
                .sortOrder(nextOrder)
                .build();
        return mapper.toNoteResponse(noteRepository.save(note));
    }

    public NoteDtos.NoteResponse update(Long id, NoteDtos.NoteRequest request) {
        Note note = findEntity(id);
        Subject subject = subjectService.findEntity(request.subjectId());
        note.setSubject(subject);
        note.setTitle(request.title().trim());
        note.setContent(request.content());
        note.setTags(mapper.tagsToStorage(request.tags()));
        if (request.isFavorite() != null) {
            note.setFavorite(request.isFavorite());
        }
        if (request.isPinned() != null) {
            note.setPinned(request.isPinned());
        }
        if (request.sortOrder() != null) {
            note.setSortOrder(request.sortOrder());
        }
        return mapper.toNoteResponse(noteRepository.save(note));
    }

    public NoteDtos.NoteResponse toggleFavorite(Long id) {
        Note note = findEntity(id);
        note.setFavorite(!note.isFavorite());
        return mapper.toNoteResponse(noteRepository.save(note));
    }

    public NoteDtos.NoteResponse togglePin(Long id) {
        Note note = findEntity(id);
        note.setPinned(!note.isPinned());
        return mapper.toNoteResponse(noteRepository.save(note));
    }

    public List<NoteDtos.NoteResponse> reorder(NoteDtos.ReorderRequest request) {
        Subject subject = subjectService.findEntity(request.subjectId());
        List<Note> notes = noteRepository.findBySubjectId(subject.getId(), Pageable.unpaged()).getContent();
        Map<Long, Note> byId = notes.stream().collect(Collectors.toMap(Note::getId, Function.identity()));

        Set<Long> subjectIds = new HashSet<>(byId.keySet());
        if (!subjectIds.containsAll(request.orderedIds()) || request.orderedIds().size() != subjectIds.size()) {
            throw new BadRequestException("orderedIds must include every note in the subject exactly once");
        }

        int index = 0;
        for (Long noteId : request.orderedIds()) {
            Note note = byId.get(noteId);
            note.setSortOrder(index * 10);
            noteRepository.save(note);
            index++;
        }

        return noteRepository.findBySubjectId(subject.getId(), PageRequest.of(0, 500, TOPIC_SORT))
                .map(mapper::toNoteResponse)
                .getContent();
    }

    public void delete(Long id) {
        noteRepository.delete(findEntity(id));
    }

    public Note findEntity(Long id) {
        return noteRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Note", id));
    }

    private int nextSortOrder(Long subjectId) {
        return noteRepository.findBySubjectId(subjectId, Pageable.unpaged()).getContent().stream()
                .mapToInt(Note::getSortOrder)
                .max()
                .orElse(-10) + 10;
    }
}
