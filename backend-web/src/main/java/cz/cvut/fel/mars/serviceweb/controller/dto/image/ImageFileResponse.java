package cz.cvut.fel.mars.serviceweb.controller.dto.image;

import org.springframework.http.MediaType;

public record ImageFileResponse(
        byte[] content,
        MediaType contentType,
        Long contentLength
) {
}
