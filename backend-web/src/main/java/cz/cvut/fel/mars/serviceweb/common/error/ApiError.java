package cz.cvut.fel.mars.serviceweb.common.error;


import java.time.Instant;
import java.util.Map;

public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String code,
        String message,
        String path,
        Map<String, String> validationErrors
) {
    public static ApiError of(
            int status,
            String error,
            String code,
            String message,
            String path
    ) {
        return new ApiError(
                Instant.now(),
                status,
                error,
                code,
                message,
                path,
                null
        );
    }

    public static ApiError validation(
            int status,
            String error,
            String code,
            String message,
            String path,
            Map<String, String> validationErrors
    ) {
        return new ApiError(
                Instant.now(),
                status,
                error,
                code,
                message,
                path,
                validationErrors
        );
    }
}
