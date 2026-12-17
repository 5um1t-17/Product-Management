package com.stockroom.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when creating or updating a resource violates uniqueness constraints.
 */
public class DuplicateResourceException extends BusinessException {

    public DuplicateResourceException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}
