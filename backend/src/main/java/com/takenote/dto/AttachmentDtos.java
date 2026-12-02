package com.takenote.dto;

public final class AttachmentDtos {

    private AttachmentDtos() {}

    public record AttachmentResponse(
            String filename,
            String originalName,
            String contentType,
            long size,
            String url
    ) {}
}
