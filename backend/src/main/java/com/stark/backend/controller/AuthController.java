package com.stark.backend.controller;

import com.stark.backend.dto.AuthResponse;
import com.stark.backend.dto.LoginRequest;
import com.stark.backend.dto.RegisterRequest;
import com.stark.backend.dto.UserResponse;
import com.stark.backend.security.AuthActor;
import com.stark.backend.service.AccountService;
import com.stark.backend.service.AuthTokenService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Separate customer and staff login. Public registration creates a customer only.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AccountService accountService;
    private final AuthTokenService authTokenService;

    public AuthController(AccountService accountService, AuthTokenService authTokenService) {
        this.accountService = accountService;
        this.authTokenService = authTokenService;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        AuthActor actor = accountService.registerCustomer(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(tokenResponse("Account created", actor));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthActor actor = accountService.login(request);
        return ResponseEntity.ok(tokenResponse("Login successful", actor));
    }

    @PostMapping("/bootstrap-admin")
    public ResponseEntity<AuthResponse> bootstrapAdmin(@Valid @RequestBody RegisterRequest request) {
        AuthActor actor = accountService.bootstrapAdmin(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(tokenResponse("Administrator created", actor));
    }

    @GetMapping("/me")
    public UserResponse me(HttpServletRequest request) {
        return UserResponse.from(currentActor(request));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            authTokenService.revoke(header.substring(7).trim());
        }
        return ResponseEntity.noContent().build();
    }

    private AuthResponse tokenResponse(String message, AuthActor actor) {
        return new AuthResponse(message, UserResponse.from(actor), authTokenService.issue(actor));
    }

    private AuthActor currentActor(HttpServletRequest request) {
        Object actor = request.getAttribute("authUser");
        if (actor instanceof AuthActor account) {
            return account;
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please log in");
    }
}
