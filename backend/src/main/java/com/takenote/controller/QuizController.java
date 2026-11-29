package com.takenote.controller;

import com.takenote.dto.PageResponse;
import com.takenote.dto.QuizDtos;
import com.takenote.service.QuizService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/quizzes")
@Tag(name = "Quizzes")
public class QuizController {

    private final QuizService quizService;

    public QuizController(QuizService quizService) {
        this.quizService = quizService;
    }

    @GetMapping
    public PageResponse<QuizDtos.QuizSummary> list(
            @RequestParam(required = false) Long subjectId,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return quizService.list(subjectId, pageable);
    }

    @GetMapping("/{id}")
    public QuizDtos.QuizResponse get(@PathVariable Long id) {
        return quizService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public QuizDtos.QuizResponse create(@Valid @RequestBody QuizDtos.QuizRequest request) {
        return quizService.create(request);
    }

    @PutMapping("/{id}")
    public QuizDtos.QuizResponse update(@PathVariable Long id,
                                        @Valid @RequestBody QuizDtos.QuizRequest request) {
        return quizService.update(id, request);
    }

    @PostMapping("/{id}/attempt")
    @Operation(summary = "Submit quiz answers and get scored result")
    public QuizDtos.QuizAttemptResult attempt(@PathVariable Long id,
                                              @Valid @RequestBody QuizDtos.QuizAttemptRequest request) {
        return quizService.attempt(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        quizService.delete(id);
    }
}
