package com.stark.backend.dto;

import com.stark.backend.security.AuthActor;

/**
 * Safe account details sent back to React.
 * There is no password field here on purpose, so the hash cannot leak.
 */
public record UserResponse(Long id, String fullName, String email, String phone, String role) {

    public static UserResponse from(AuthActor actor) {
        return new UserResponse(
                actor.getId(),
                actor.getFullName(),
                actor.getEmail(),
                actor.getPhone(),
                actor.getRole().name()
        );
    }
}
