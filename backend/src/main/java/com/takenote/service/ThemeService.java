package com.takenote.service;

import com.takenote.dto.ThemeDtos;
import com.takenote.entity.Subject;
import com.takenote.entity.Theme;
import com.takenote.exception.BadRequestException;
import com.takenote.exception.ResourceNotFoundException;
import com.takenote.repository.NoteRepository;
import com.takenote.repository.ThemeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class ThemeService {

    private final ThemeRepository themeRepository;
    private final NoteRepository noteRepository;
    private final SubjectService subjectService;

    public ThemeService(ThemeRepository themeRepository,
                        NoteRepository noteRepository,
                        SubjectService subjectService) {
        this.themeRepository = themeRepository;
        this.noteRepository = noteRepository;
        this.subjectService = subjectService;
    }

    @Transactional(readOnly = true)
    public List<ThemeDtos.ThemeResponse> list(Long subjectId) {
        List<Theme> themes = subjectId != null
                ? themeRepository.findBySubjectIdOrderBySortOrderAscNameAsc(subjectId)
                : themeRepository.findAll().stream()
                        .sorted((a, b) -> {
                            int bySubject = a.getSubject().getName().compareToIgnoreCase(b.getSubject().getName());
                            if (bySubject != 0) return bySubject;
                            if (a.getSortOrder() != b.getSortOrder()) return Integer.compare(a.getSortOrder(), b.getSortOrder());
                            return a.getName().compareToIgnoreCase(b.getName());
                        })
                        .toList();
        return themes.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ThemeDtos.ThemeResponse get(Long id) {
        return toResponse(findEntity(id));
    }

    public ThemeDtos.ThemeResponse create(ThemeDtos.ThemeRequest request) {
        Subject subject = subjectService.findEntity(request.subjectId());
        String name = request.name().trim();
        if (themeRepository.existsBySubjectIdAndNameIgnoreCase(subject.getId(), name)) {
            throw new BadRequestException("Theme already exists in this subject: " + name);
        }
        int order = request.sortOrder() != null
                ? request.sortOrder()
                : (int) themeRepository.countBySubjectId(subject.getId()) * 10;
        Theme theme = Theme.builder()
                .subject(subject)
                .name(name)
                .description(blankToNull(request.description()))
                .sortOrder(order)
                .build();
        return toResponse(themeRepository.save(theme));
    }

    public ThemeDtos.ThemeResponse update(Long id, ThemeDtos.ThemeRequest request) {
        Theme theme = findEntity(id);
        Subject subject = subjectService.findEntity(request.subjectId());
        String name = request.name().trim();
        themeRepository.findBySubjectIdAndNameIgnoreCase(subject.getId(), name)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new BadRequestException("Theme already exists in this subject: " + name);
                });
        theme.setSubject(subject);
        theme.setName(name);
        theme.setDescription(blankToNull(request.description()));
        if (request.sortOrder() != null) {
            theme.setSortOrder(request.sortOrder());
        }
        return toResponse(themeRepository.save(theme));
    }

    public void delete(Long id) {
        Theme theme = findEntity(id);
        long topics = noteRepository.countByThemeId(theme.getId());
        if (topics > 0) {
            throw new BadRequestException("Cannot delete theme while it still has topics");
        }
        themeRepository.delete(theme);
    }

    public Theme findEntity(Long id) {
        return themeRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Theme", id));
    }

    /** Ensure each subject has at least one theme (used by migrations / seed). */
    public Theme ensureDefaultTheme(Subject subject) {
        return themeRepository.findBySubjectIdAndNameIgnoreCase(subject.getId(), "General")
                .orElseGet(() -> themeRepository.save(Theme.builder()
                        .subject(subject)
                        .name("General")
                        .description("Default theme")
                        .sortOrder(0)
                        .build()));
    }

    public ThemeDtos.ThemeResponse toResponse(Theme theme) {
        return new ThemeDtos.ThemeResponse(
                theme.getId(),
                theme.getSubject().getId(),
                theme.getSubject().getName(),
                theme.getName(),
                theme.getDescription(),
                theme.getSortOrder(),
                noteRepository.countByThemeId(theme.getId()),
                theme.getCreatedAt(),
                theme.getUpdatedAt()
        );
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }
}
