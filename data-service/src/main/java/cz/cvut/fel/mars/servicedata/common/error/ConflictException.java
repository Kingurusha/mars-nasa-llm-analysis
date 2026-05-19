package cz.cvut.fel.mars.servicedata.common.error;

import org.springframework.http.HttpStatus;

public class ConflictException extends ApiException {

    public ConflictException(String message, String code) {
        super(HttpStatus.CONFLICT, message, code);
    }
}
