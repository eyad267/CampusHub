package com.campushub.exception;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class ValidationException extends RuntimeException {

    private final Map<String, String> fieldErrors;

    public ValidationException(String message) {
        super(message);
        this.fieldErrors = Collections.emptyMap();
    }

    public ValidationException(String message, Map<String, String> fieldErrors) {
        super(message);
        if (fieldErrors == null) {
            this.fieldErrors = Collections.emptyMap();
        } else {
            this.fieldErrors = new LinkedHashMap<>(fieldErrors);
        }
    }

    public Map<String, String> getFieldErrors() {
        return fieldErrors;
    }
}
