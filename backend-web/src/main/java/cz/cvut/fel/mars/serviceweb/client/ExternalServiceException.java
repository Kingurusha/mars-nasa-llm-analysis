package cz.cvut.fel.mars.serviceweb.client;

import org.springframework.http.HttpStatusCode;

public class ExternalServiceException extends RuntimeException {

    private final HttpStatusCode statusCode;
    private final String serviceName;
    private final String responseBody;

    public ExternalServiceException(
            String serviceName,
            HttpStatusCode statusCode,
            String responseBody
    ) {
        super("External service '%s' returned status %s".formatted(serviceName, statusCode));
        this.serviceName = serviceName;
        this.statusCode = statusCode;
        this.responseBody = responseBody;
    }

    public HttpStatusCode getStatusCode() {
        return statusCode;
    }

    public String getServiceName() {
        return serviceName;
    }

    public String getResponseBody() {
        return responseBody;
    }
}
