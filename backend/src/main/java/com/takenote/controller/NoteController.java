package com.takenote.controller;

import com.takenote.dto.NoteDtos;
import com.takenote.dto.PageResponse;
import com.takenote.service.NoteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notes")
@Tag(name = "Notes")
public class NoteController {

    private final NoteService noteService;

    public NoteController(NoteService noteService) {
        this.noteService = noteService;
    }

    @GetMapping
    @Operation(summary = "List topics; filter by subjectId, themeId, or favorite=true")
    public PageResponse<NoteDtos.NoteResponse> list(
            @RequestParam(required = false) Long subjectId,
            @RequestParam(required = false) Long themeId,
            @RequestParam(required = false) Boolean favorite,
            @PageableDefault(size = 20, sort = "updatedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return noteService.list(subjectId, themeId, favorite, pageable);
    }

    @GetMapping("/{id}")
    public NoteDtos.NoteResponse get(@PathVariable Long id) {
        return noteService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NoteDtos.NoteResponse create(@Valid @RequestBody NoteDtos.NoteRequest request) {
        return noteService.create(request);
    }

    @PutMapping("/{id}")
    public NoteDtos.NoteResponse update(@PathVariable Long id,
                                        @Valid @RequestBody NoteDtos.NoteRequest request) {
        return noteService.update(id, request);
    }

    @PatchMapping("/{id}/favorite")
    public NoteDtos.NoteResponse toggleFavorite(@PathVariable Long id) {
        return noteService.toggleFavorite(id);
    }

    @PatchMapping("/{id}/pin")
    @Operation(summary = "Toggle pinned state (pinned topics sort first within a theme)")
    public NoteDtos.NoteResponse togglePin(@PathVariable Long id) {
        return noteService.togglePin(id);
    }

    @PutMapping("/reorder")
    @Operation(summary = "Persist manual topic order within a theme")
    public List<NoteDtos.NoteResponse> reorder(@Valid @RequestBody NoteDtos.ReorderRequest request) {
        return noteService.reorder(request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        noteService.delete(id);
    }
}
