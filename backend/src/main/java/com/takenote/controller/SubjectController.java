package com.takenote.controller;

import com.takenote.dto.PageResponse;
import com.takenote.dto.SubjectDtos;
import com.takenote.service.SubjectService;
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
@RequestMapping("/api/subjects")
@Tag(name = "Subjects")
public class SubjectController {

    private final SubjectService subjectService;

    public SubjectController(SubjectService subjectService) {
        this.subjectService = subjectService;
    }

    @GetMapping
    @Operation(summary = "List subjects (paginated)")
    public PageResponse<SubjectDtos.SubjectResponse> list(
            @PageableDefault(size = 20, sort = "updatedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return subjectService.list(pageable);
    }

    @GetMapping("/dashboard")
    @Operation(summary = "Dashboard subjects with counts and last activity")
    public List<SubjectDtos.SubjectResponse> dashboard() {
        return subjectService.dashboard();
    }

    @GetMapping("/{id}")
    public SubjectDtos.SubjectResponse get(@PathVariable Long id) {
        return subjectService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SubjectDtos.SubjectResponse create(@Valid @RequestBody SubjectDtos.SubjectRequest request) {
        return subjectService.create(request);
    }

    @PutMapping("/{id}")
    public SubjectDtos.SubjectResponse update(@PathVariable Long id,
                                              @Valid @RequestBody SubjectDtos.SubjectRequest request) {
        return subjectService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        subjectService.delete(id);
    }
}
