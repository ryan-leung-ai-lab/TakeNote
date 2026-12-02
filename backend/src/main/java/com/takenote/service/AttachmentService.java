package com.takenote.service;

import com.takenote.dto.AttachmentDtos;
import com.takenote.exception.BadRequestException;
import com.takenote.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class AttachmentService {

    private static final Set<String> ALLOWED_TYPES = Set.of(
            "image/png",
            "image/jpeg",
            "image/gif",
            "image/webp",
            "image/svg+xml"
    );

    private static final Map<String, String> EXT_BY_TYPE = Map.of(
            "image/png", ".png",
            "image/jpeg", ".jpg",
            "image/gif", ".gif",
            "image/webp", ".webp",
            "image/svg+xml", ".svg"
    );

    private final Path uploadRoot;
    private final long maxBytes;

    public AttachmentService(
            @Value("${takenote.uploads.dir:./data/uploads}") String uploadDir,
            @Value("${takenote.uploads.max-bytes:5242880}") long maxBytes) {
        this.uploadRoot = Path.of(uploadDir).toAbsolutePath().normalize();
        this.maxBytes = maxBytes;
    }

    @PostConstruct
    void init() throws IOException {
        Files.createDirectories(uploadRoot);
    }

    public AttachmentDtos.AttachmentResponse store(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("File is required");
        }
        if (file.getSize() > maxBytes) {
            throw new BadRequestException("File exceeds max size of " + maxBytes + " bytes");
        }

        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new BadRequestException("Unsupported file type. Allowed: PNG, JPEG, GIF, WebP, SVG");
        }

        String ext = EXT_BY_TYPE.getOrDefault(contentType.toLowerCase(Locale.ROOT), "");
        String storedName = UUID.randomUUID() + ext;
        Path target = uploadRoot.resolve(storedName).normalize();
        if (!target.startsWith(uploadRoot)) {
            throw new BadRequestException("Invalid storage path");
        }

        Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);

        String original = file.getOriginalFilename() == null ? storedName : file.getOriginalFilename();
        return new AttachmentDtos.AttachmentResponse(
                storedName,
                original,
                contentType,
                file.getSize(),
                "/api/attachments/" + storedName
        );
    }

    public Resource loadAsResource(String filename) {
        validateFilename(filename);
        try {
            Path file = uploadRoot.resolve(filename).normalize();
            if (!file.startsWith(uploadRoot) || !Files.exists(file) || !Files.isRegularFile(file)) {
                throw ResourceNotFoundException.of("Attachment", null);
            }
            Resource resource = new UrlResource(file.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw ResourceNotFoundException.of("Attachment", null);
            }
            return resource;
        } catch (MalformedURLException e) {
            throw ResourceNotFoundException.of("Attachment", null);
        }
    }

    public MediaType mediaTypeFor(String filename) {
        validateFilename(filename);
        try {
            String probe = Files.probeContentType(uploadRoot.resolve(filename));
            if (probe != null) {
                return MediaType.parseMediaType(probe);
            }
        } catch (IOException ignored) {
            // fall through
        }
        String lower = filename.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".png")) return MediaType.IMAGE_PNG;
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return MediaType.IMAGE_JPEG;
        if (lower.endsWith(".gif")) return MediaType.IMAGE_GIF;
        if (lower.endsWith(".webp")) return MediaType.parseMediaType("image/webp");
        if (lower.endsWith(".svg")) return MediaType.parseMediaType("image/svg+xml");
        return MediaType.APPLICATION_OCTET_STREAM;
    }

    private void validateFilename(String filename) {
        if (filename == null || filename.isBlank()
                || filename.contains("..")
                || filename.contains("/")
                || filename.contains("\\")) {
            throw new BadRequestException("Invalid filename");
        }
    }
}
