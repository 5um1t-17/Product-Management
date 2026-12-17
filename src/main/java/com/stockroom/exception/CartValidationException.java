package com.stockroom.exception;

import java.util.List;
import org.springframework.http.HttpStatus;

/**
 * Thrown when mandatory pre-payment cart validation fails.
 */
public class CartValidationException extends BusinessException {

    private final List<String> errors;

    public CartValidationException(String message, List<String> errors) {
        super(HttpStatus.BAD_REQUEST, message);
        this.errors = errors == null ? List.of() : List.copyOf(errors);
    }

    public List<String> getErrors() {
        return errors;
    }
}
