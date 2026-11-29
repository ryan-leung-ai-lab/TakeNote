package com.takenote.controller;

import com.takenote.dto.FlashcardDtos;
import com.takenote.dto.PageResponse;
import com.takenote.service.FlashcardService;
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
@RequestMapping("/api/flashcards")
@Tag(name = "Flashcards")
public class FlashcardController {

    private final FlashcardService flashcardService;

    public FlashcardController(FlashcardService flashcardService) {
        this.flashcardService = flashcardService;
    }

    @GetMapping
    public PageResponse<FlashcardDtos.FlashcardResponse> list(
            @RequestParam(required = false) Long subjectId,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return flashcardService.list(subjectId, pageable);
    }

    @GetMapping("/review")
    @Operation(summary = "Cards due for review (optional subjectId filter)")
    public List<FlashcardDtos.FlashcardResponse> dueForReview(
            @RequestParam(required = false) Long subjectId) {
        return flashcardService.dueForReview(subjectId);
    }

    @GetMapping("/{id}")
    public FlashcardDtos.FlashcardResponse get(@PathVariable Long id) {
        return flashcardService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FlashcardDtos.FlashcardResponse create(@Valid @RequestBody FlashcardDtos.FlashcardRequest request) {
        return flashcardService.create(request);
    }

    @PutMapping("/{id}")
    public FlashcardDtos.FlashcardResponse update(@PathVariable Long id,
                                                  @Valid @RequestBody FlashcardDtos.FlashcardRequest request) {
        return flashcardService.update(id, request);
    }

    @PostMapping("/{id}/review")
    @Operation(summary = "Submit know / don't know review result")
    public FlashcardDtos.FlashcardResponse review(@PathVariable Long id,
                                                  @Valid @RequestBody FlashcardDtos.ReviewRequest request) {
        return flashcardService.review(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        flashcardService.delete(id);
    }
}
