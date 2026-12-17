package com.stockroom.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when requested quantity exceeds available inventory.
 */
public class InsufficientInventoryException extends BusinessException {

    public InsufficientInventoryException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}
