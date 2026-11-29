package com.takenote.service;

import com.takenote.dto.NoteDtos;
import com.takenote.dto.PageResponse;
import com.takenote.entity.Note;
import com.takenote.entity.Subject;
import com.takenote.exception.ResourceNotFoundException;
import com.takenote.mapper.EntityMapper;
import com.takenote.repository.NoteRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class NoteService {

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
        Page<Note> page;
        if (Boolean.TRUE.equals(favorite)) {
            page = noteRepository.findByIsFavoriteTrue(pageable);
        } else if (subjectId != null) {
            page = noteRepository.findBySubjectId(subjectId, pageable);
        } else {
            page = noteRepository.findAll(pageable);
        }
        return PageResponse.from(page.map(mapper::toNoteResponse));
    }

    @Transactional(readOnly = true)
    public NoteDtos.NoteResponse get(Long id) {
        return mapper.toNoteResponse(findEntity(id));
    }

    public NoteDtos.NoteResponse create(NoteDtos.NoteRequest request) {
        Subject subject = subjectService.findEntity(request.subjectId());
        Note note = Note.builder()
                .subject(subject)
                .title(request.title().trim())
                .content(request.content())
                .tags(mapper.tagsToStorage(request.tags()))
                .isFavorite(Boolean.TRUE.equals(request.isFavorite()))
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
        return mapper.toNoteResponse(noteRepository.save(note));
    }

    public NoteDtos.NoteResponse toggleFavorite(Long id) {
        Note note = findEntity(id);
        note.setFavorite(!note.isFavorite());
        return mapper.toNoteResponse(noteRepository.save(note));
    }

    public void delete(Long id) {
        noteRepository.delete(findEntity(id));
    }

    public Note findEntity(Long id) {
        return noteRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Note", id));
    }
}
