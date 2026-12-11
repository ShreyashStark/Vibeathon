package com.stark.backend.exception;

import com.stark.backend.dto.ErrorResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.util.stream.Collectors;

/**
 * Turns exceptions into a small JSON body: { "message": "..." }.
 * The client never receives a stack trace or a password.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getDefaultMessage())
                .filter(text -> text != null && !text.isBlank())
                .distinct()
                .collect(Collectors.joining(" "));
        if (message.isBlank()) {
            message = "Please check the form and try again.";
        }
        return ResponseEntity.badRequest().body(new ErrorResponse(message));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadable(HttpMessageNotReadableException ex) {
        return ResponseEntity.badRequest().body(new ErrorResponse("Request body is missing or invalid JSON."));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResponse> handleStatus(ResponseStatusException ex) {
        String message = ex.getReason() == null ? "Request failed" : ex.getReason();
        return ResponseEntity.status(ex.getStatusCode()).body(new ErrorResponse(message));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDuplicate(DataIntegrityViolationException ex) {
        String mapped = mapConstraint(ex.getMostSpecificCause().getMessage());
        if (mapped != null) {
            HttpStatus status = mapped.contains("past") ? HttpStatus.BAD_REQUEST : HttpStatus.CONFLICT;
            return ResponseEntity.status(status).body(new ErrorResponse(mapped));
        }
        log.warn("Database constraint rejected a save");
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponse("That change conflicts with existing data."));
    }

    @ExceptionHandler(org.springframework.dao.DataAccessException.class)
    public ResponseEntity<ErrorResponse> handleDataAccess(org.springframework.dao.DataAccessException ex) {
        if (ex instanceof DataIntegrityViolationException integrity) {
            return handleDuplicate(integrity);
        }
        String message = ex.getMostSpecificCause() == null ? ex.getMessage() : ex.getMostSpecificCause().getMessage();
        String mapped = mapConstraint(message);
        if (mapped != null) {
            HttpStatus status = mapped.contains("past") ? HttpStatus.BAD_REQUEST : HttpStatus.CONFLICT;
            return ResponseEntity.status(status).body(new ErrorResponse(mapped));
        }
        log.error("Database error", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse("Something went wrong. Please try again."));
    }

    private String mapConstraint(String details) {
        if (details == null) {
            return null;
        }
        String text = details.toLowerCase();
        if (text.contains("email")) {
            return "An account with this email already exists";
        }
        if (text.contains("table_number")) {
            return "Table number is already in use";
        }
        if (text.contains("overlap") || text.contains("exclusion")) {
            return "This table already has a reservation at that time";
        }
        if (text.contains("capacity")) {
            return "Guest count exceeds table capacity";
        }
        if (text.contains("past")) {
            return "Reservation date cannot be in the past";
        }
        if (text.contains("inactive")) {
            return "Table is inactive";
        }
        if (text.contains("end time")) {
            return "End time must be after start time";
        }
        return null;
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex) {
        // Spring already knows the right status for these (404, 405, and similar).
        if (ex instanceof org.springframework.web.ErrorResponse springError
                && !(ex instanceof ResponseStatusException)) {
            String message = springError.getBody().getDetail();
            if (message == null || message.isBlank()) {
                message = springError.getBody().getTitle();
            }
            if (message == null || message.isBlank()) {
                message = "Request failed";
            }
            return ResponseEntity.status(springError.getStatusCode()).body(new ErrorResponse(message));
        }
        log.error("Unexpected error", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse("Something went wrong. Please try again."));
    }
}
