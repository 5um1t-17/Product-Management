package com.stockroom.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when an authenticated caller attempts an action outside their role or resource ownership.
 */
public class UnauthorizedOperationException extends BusinessException {

    public UnauthorizedOperationException(String message) {
        super(HttpStatus.FORBIDDEN, message);
    }
}
