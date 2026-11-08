package com.dailylife.common.error;

import org.springframework.http.HttpStatus;

/** A 422 validation error on a single field, raised from service-layer rules. */
public class FieldValidationException extends ApiException {

    private final String field;

    public FieldValidationException(String field, String message) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, "VALIDATION_ERROR", message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
