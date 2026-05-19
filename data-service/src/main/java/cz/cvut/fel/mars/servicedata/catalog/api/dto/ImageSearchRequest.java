package cz.cvut.fel.mars.servicedata.catalog.api.dto;

public record ImageSearchRequest(
        String query,
        String mission,
        String instrument,
        Integer limit
) {
}
