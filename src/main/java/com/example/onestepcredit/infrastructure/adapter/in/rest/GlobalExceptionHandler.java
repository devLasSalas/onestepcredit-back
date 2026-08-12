package com.example.onestepcredit.infrastructure.adapter.in.rest;

import com.example.onestepcredit.domain.exception.CreditNotFoundException;
import com.example.onestepcredit.domain.exception.DuplicateCreditException;
import com.example.onestepcredit.domain.exception.InvalidCreditException;
import com.example.onestepcredit.domain.exception.InvalidCredentialsException;
import com.example.onestepcredit.infrastructure.adapter.in.rest.dto.ApiErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(
            MethodArgumentNotValidException exception, HttpServletRequest request) {
        List<ApiErrorResponse.FieldError> fieldErrors = collapseToOnePerField(
                exception.getBindingResult().getFieldErrors());

        return ResponseEntity.badRequest().body(ApiErrorResponse.withFields(
                HttpStatus.BAD_REQUEST.value(),
                "VALIDATION_ERROR",
                "Revisa los datos ingresados.",
                request.getRequestURI(),
                fieldErrors
        ));
    }

    private static final List<String> ERROR_PRIORITY =
            List.of("NotBlank", "NotNull", "Size", "Digits", "Min", "Max",
                    "DecimalMin", "DecimalMax", "Email", "Pattern");

    private static List<ApiErrorResponse.FieldError> collapseToOnePerField(
            List<org.springframework.validation.FieldError> errors) {
        Map<String, org.springframework.validation.FieldError> byField = new LinkedHashMap<>();

        for (org.springframework.validation.FieldError error : errors) {
            byField.merge(error.getField(), error,
                    (current, candidate) -> rank(candidate) < rank(current) ? candidate : current);
        }

        return byField.values().stream()
                .map(error -> new ApiErrorResponse.FieldError(
                        error.getField(),
                        error.getDefaultMessage() == null
                                ? "Valor invalido"
                                : error.getDefaultMessage()))
                .toList();
    }

    private static int rank(org.springframework.validation.FieldError error) {
        int index = ERROR_PRIORITY.indexOf(error.getCode());
        return index < 0 ? Integer.MAX_VALUE : index;
    }

    @ExceptionHandler(InvalidCreditException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidCredit(
            InvalidCreditException exception, HttpServletRequest request) {
        return ResponseEntity.badRequest().body(ApiErrorResponse.withFields(
                HttpStatus.BAD_REQUEST.value(),
                "VALIDATION_ERROR",
                exception.getMessage(),
                request.getRequestURI(),
                List.of(new ApiErrorResponse.FieldError(exception.getField(), exception.getMessage()))
        ));
    }

    @ExceptionHandler(DuplicateCreditException.class)
    public ResponseEntity<ApiErrorResponse> handleDuplicate(
            DuplicateCreditException exception, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiErrorResponse.withFields(
                HttpStatus.CONFLICT.value(),
                "DUPLICATE_CREDIT",
                exception.getMessage(),
                request.getRequestURI(),
                List.of(new ApiErrorResponse.FieldError("clientDocument", exception.getMessage()))
        ));
    }

    @ExceptionHandler(CreditNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleNotFound(
            CreditNotFoundException exception, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiErrorResponse.of(
                HttpStatus.NOT_FOUND.value(),
                "NOT_FOUND",
                exception.getMessage(),
                request.getRequestURI()
        ));
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidCredentials(
            InvalidCredentialsException exception, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ApiErrorResponse.of(
                HttpStatus.UNAUTHORIZED.value(),
                "INVALID_CREDENTIALS",
                exception.getMessage(),
                request.getRequestURI()
        ));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleUnreadable(HttpServletRequest request) {
        return ResponseEntity.badRequest().body(ApiErrorResponse.of(
                HttpStatus.BAD_REQUEST.value(),
                "MALFORMED_REQUEST",
                "El cuerpo de la peticion no es un JSON valido.",
                request.getRequestURI()
        ));
    }

    @ExceptionHandler({
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class
    })
    public ResponseEntity<ApiErrorResponse> handleBadParameter(HttpServletRequest request) {
        return ResponseEntity.badRequest().body(ApiErrorResponse.of(
                HttpStatus.BAD_REQUEST.value(),
                "INVALID_PARAMETER",
                "Alguno de los parametros de la peticion no es valido.",
                request.getRequestURI()
        ));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleNoResource(HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiErrorResponse.of(
                HttpStatus.NOT_FOUND.value(),
                "NOT_FOUND",
                "La ruta solicitada no existe.",
                request.getRequestURI()
        ));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiErrorResponse> handleMethodNotSupported(HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(ApiErrorResponse.of(
                HttpStatus.METHOD_NOT_ALLOWED.value(),
                "METHOD_NOT_ALLOWED",
                "El metodo HTTP no esta permitido en esta ruta.",
                request.getRequestURI()
        ));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpected(
            Exception exception, HttpServletRequest request) {
        log.error("Error no controlado en {}", request.getRequestURI(), exception);

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(ApiErrorResponse.of(
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                "INTERNAL_ERROR",
                "Ocurrio un error inesperado. Intenta mas tarde.",
                request.getRequestURI()
        ));
    }
}
