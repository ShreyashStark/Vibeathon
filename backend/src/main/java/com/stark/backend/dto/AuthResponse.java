package com.stark.backend.dto;

/**
 * Success JSON for register and login: a message plus the safe user details.
 */
public record AuthResponse(String message, UserResponse user, String token) {
}
