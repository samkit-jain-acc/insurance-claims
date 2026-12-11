package com.insurance.claims.config;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.insurance.claims.claim.ClaimConflictException;
import com.insurance.claims.claim.ClaimNotFoundException;
import com.insurance.claims.claim.InvalidOfficerException;
import com.insurance.claims.claim.TerminalClaimException;
import com.insurance.claims.claim.InvalidClaimTransitionException;
import com.insurance.claims.claim.AdditionalInformationNotFoundException;
import com.insurance.claims.claim.InvalidAdditionalInformationOperationException;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException exception) {
        Map<String, String> fields = new LinkedHashMap<>();
        exception.getBindingResult().getFieldErrors()
            .forEach(error -> fields.put(error.getField(), error.getDefaultMessage()));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", OffsetDateTime.now());
        body.put("status", HttpStatus.BAD_REQUEST.value());
        body.put("error", "VALIDATION_ERROR");
        body.put("fields", fields);
        return ResponseEntity.badRequest().body(body);
    }

    @ExceptionHandler(ClaimNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleClaimNotFound(ClaimNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, "CLAIM_NOT_FOUND", exception.getMessage());
    }

    @ExceptionHandler(InvalidOfficerException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidOfficer(InvalidOfficerException exception) {
        return problem(HttpStatus.BAD_REQUEST, "INVALID_OFFICER", exception.getMessage());
    }

    @ExceptionHandler(TerminalClaimException.class)
    public ResponseEntity<Map<String, Object>> handleTerminalClaim(TerminalClaimException exception) {
        return problem(HttpStatus.CONFLICT, "TERMINAL_CLAIM", exception.getMessage());
    }

    @ExceptionHandler(ClaimConflictException.class)
    public ResponseEntity<Map<String, Object>> handleClaimConflict(ClaimConflictException exception) {
        return problem(HttpStatus.CONFLICT, "CLAIM_CONFLICT", exception.getMessage());
    }

    @ExceptionHandler(InvalidClaimTransitionException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidClaimTransition(InvalidClaimTransitionException exception) {
        return problem(HttpStatus.CONFLICT, "INVALID_CLAIM_TRANSITION", exception.getMessage());
    }

    @ExceptionHandler(AdditionalInformationNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleAdditionalInformationNotFound(AdditionalInformationNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, "ADDITIONAL_INFORMATION_NOT_FOUND", exception.getMessage());
    }

    @ExceptionHandler(InvalidAdditionalInformationOperationException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidAdditionalInformationOperation(InvalidAdditionalInformationOperationException exception) {
        return problem(HttpStatus.CONFLICT, "INVALID_ADDITIONAL_INFORMATION_OPERATION", exception.getMessage());
    }

    private ResponseEntity<Map<String, Object>> problem(HttpStatus status, String error, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", OffsetDateTime.now());
        body.put("status", status.value());
        body.put("error", error);
        body.put("message", message);
        return ResponseEntity.status(status).body(body);
    }
}