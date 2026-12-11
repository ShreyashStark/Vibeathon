package com.stark.backend.dto;

/**
 * Error JSON. The React forms read the message field.
 */
public record ErrorResponse(String message) {
}
