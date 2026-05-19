package cz.cvut.fel.mars.servicedata.common.error;

import org.springframework.http.HttpStatus;

public class BadRequestException extends ApiException {

    public BadRequestException(String message, String code) {
        super(HttpStatus.BAD_REQUEST, message, code);
    }
}
