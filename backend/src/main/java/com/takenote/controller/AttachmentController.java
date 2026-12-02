package com.takenote.controller;

import com.takenote.dto.AttachmentDtos;
import com.takenote.service.AttachmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/attachments")
@Tag(name = "Attachments")
public class AttachmentController {

    private final AttachmentService attachmentService;

    public AttachmentController(AttachmentService attachmentService) {
        this.attachmentService = attachmentService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Upload an image attachment for notes")
    public AttachmentDtos.AttachmentResponse upload(@RequestPart("file") MultipartFile file) throws IOException {
        return attachmentService.store(file);
    }

    @GetMapping("/{filename}")
    @Operation(summary = "Download / display a stored attachment")
    public ResponseEntity<Resource> get(@PathVariable String filename) {
        Resource resource = attachmentService.loadAsResource(filename);
        MediaType type = attachmentService.mediaTypeFor(filename);
        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "public, max-age=31536000")
                .contentType(type)
                .body(resource);
    }
}
