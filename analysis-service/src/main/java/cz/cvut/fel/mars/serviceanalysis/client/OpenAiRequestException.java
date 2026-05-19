package cz.cvut.fel.mars.serviceanalysis.client;

import org.springframework.http.HttpStatusCode;

public class OpenAiRequestException extends RuntimeException {
    private final int statusCode;
    private final String responseBody;

    public OpenAiRequestException(HttpStatusCode statusCode, String responseBody) {
        super("OpenAI request failed with status " + statusCode.value());
        this.statusCode = statusCode.value();
        this.responseBody = responseBody;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public String getResponseBody() {
        return responseBody;
    }
}
