package cz.cvut.fel.mars.servicedata.common.error;

public record ErrorResponse(
        String message,
        String code
) {
}
