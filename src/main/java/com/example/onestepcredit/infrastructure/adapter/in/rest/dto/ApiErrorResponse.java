package com.example.onestepcredit.infrastructure.adapter.in.rest.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Error devuelto por la API")
public record ApiErrorResponse(
        Instant timestamp,
        int status,
        String code,
        String message,
        String path,
        List<FieldError> errors
) {
    public static ApiErrorResponse of(int status, String code, String message, String path) {
        return new ApiErrorResponse(Instant.now(), status, code, message, path, null);
    }

    public static ApiErrorResponse withFields(
            int status, String code, String message, String path, List<FieldError> errors) {
        return new ApiErrorResponse(Instant.now(), status, code, message, path,
                errors.isEmpty() ? null : errors);
    }

    @Schema(description = "Error de validacion de un campo concreto")
    public record FieldError(String field, String defaultMessage) {
    }
}
