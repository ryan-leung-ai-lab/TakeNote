package com.takenote.controller;

import com.takenote.dto.ThemeDtos;
import com.takenote.service.ThemeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/themes")
@Tag(name = "Themes")
public class ThemeController {

    private final ThemeService themeService;

    public ThemeController(ThemeService themeService) {
        this.themeService = themeService;
    }

    @GetMapping
    @Operation(summary = "List themes; optionally filter by subjectId")
    public List<ThemeDtos.ThemeResponse> list(@RequestParam(required = false) Long subjectId) {
        return themeService.list(subjectId);
    }

    @GetMapping("/{id}")
    public ThemeDtos.ThemeResponse get(@PathVariable Long id) {
        return themeService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ThemeDtos.ThemeResponse create(@Valid @RequestBody ThemeDtos.ThemeRequest request) {
        return themeService.create(request);
    }

    @PutMapping("/{id}")
    public ThemeDtos.ThemeResponse update(@PathVariable Long id,
                                          @Valid @RequestBody ThemeDtos.ThemeRequest request) {
        return themeService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        themeService.delete(id);
    }
}
