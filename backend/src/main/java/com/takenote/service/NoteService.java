package com.takenote.service;

import com.takenote.dto.NoteDtos;
import com.takenote.dto.PageResponse;
import com.takenote.entity.Note;
import com.takenote.entity.Subject;
import com.takenote.entity.Theme;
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
    private final ThemeService themeService;
    private final EntityMapper mapper;

    public NoteService(NoteRepository noteRepository,
                       SubjectService subjectService,
                       ThemeService themeService,
                       EntityMapper mapper) {
        this.noteRepository = noteRepository;
        this.subjectService = subjectService;
        this.themeService = themeService;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public PageResponse<NoteDtos.NoteResponse> list(Long subjectId, Long themeId, Boolean favorite, Pageable pageable) {
        Pageable sorted = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), TOPIC_SORT);
        Page<Note> page;
        if (Boolean.TRUE.equals(favorite)) {
            page = noteRepository.findByIsFavoriteTrue(sorted);
        } else if (themeId != null) {
            page = noteRepository.findByThemeId(themeId, sorted);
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
        Theme theme = resolveTheme(request);
        Subject subject = theme.getSubject();
        int nextOrder = request.sortOrder() != null
                ? request.sortOrder()
                : nextSortOrder(theme.getId());
        Note note = Note.builder()
                .subject(subject)
                .theme(theme)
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
        Theme theme = resolveTheme(request);
        note.setTheme(theme);
        note.setSubject(theme.getSubject());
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
        Theme theme = themeService.findEntity(request.themeId());
        List<Note> notes = noteRepository.findByThemeId(theme.getId(), Pageable.unpaged()).getContent();
        Map<Long, Note> byId = notes.stream().collect(Collectors.toMap(Note::getId, Function.identity()));

        Set<Long> themeNoteIds = new HashSet<>(byId.keySet());
        if (!themeNoteIds.containsAll(request.orderedIds()) || request.orderedIds().size() != themeNoteIds.size()) {
            throw new BadRequestException("orderedIds must include every topic in the theme exactly once");
        }

        int index = 0;
        for (Long noteId : request.orderedIds()) {
            Note note = byId.get(noteId);
            note.setSortOrder(index * 10);
            noteRepository.save(note);
            index++;
        }

        return noteRepository.findByThemeId(theme.getId(), PageRequest.of(0, 500, TOPIC_SORT))
                .map(mapper::toNoteResponse)
                .getContent();
    }

    public void delete(Long id) {
        noteRepository.delete(findEntity(id));
    }

    public Note findEntity(Long id) {
        return noteRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Topic", id));
    }

    private Theme resolveTheme(NoteDtos.NoteRequest request) {
        if (request.themeId() != null) {
            Theme theme = themeService.findEntity(request.themeId());
            if (request.subjectId() != null && !theme.getSubject().getId().equals(request.subjectId())) {
                throw new BadRequestException("themeId does not belong to subjectId");
            }
            return theme;
        }
        if (request.subjectId() != null) {
            Subject subject = subjectService.findEntity(request.subjectId());
            return themeService.ensureDefaultTheme(subject);
        }
        throw new BadRequestException("themeId or subjectId is required");
    }

    private int nextSortOrder(Long themeId) {
        return noteRepository.findByThemeId(themeId, Pageable.unpaged()).getContent().stream()
                .mapToInt(Note::getSortOrder)
                .max()
                .orElse(-10) + 10;
    }
}
