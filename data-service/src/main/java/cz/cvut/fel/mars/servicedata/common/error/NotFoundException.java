package cz.cvut.fel.mars.servicedata.common.error;

import org.springframework.http.HttpStatus;

public class NotFoundException extends ApiException {

    public NotFoundException(String message, String code) {
        super(HttpStatus.NOT_FOUND, message, code);
    }
}
