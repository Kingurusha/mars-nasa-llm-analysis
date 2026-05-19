package cz.cvut.fel.mars.servicedata.catalog.api.dto;

public record ImageFileData(
        byte[] bytes,
        String contentType
) {
}
