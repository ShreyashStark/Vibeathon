package com.stark.backend.config;

import com.stark.backend.entity.UserRole;
import com.stark.backend.security.AuthActor;
import com.stark.backend.service.AuthTokenService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final AuthTokenService authTokenService;

    public AuthInterceptor(AuthTokenService authTokenService) {
        this.authTokenService = authTokenService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws IOException {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String path = request.getRequestURI();
        String method = request.getMethod();
        if (isPublic(path, method)) {
            return true;
        }

        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            deny(response, HttpStatus.UNAUTHORIZED, "Please log in");
            return false;
        }

        AuthActor actor;
        try {
            actor = authTokenService.requireActor(header.substring(7).trim());
        } catch (ResponseStatusException ex) {
            deny(response, HttpStatus.UNAUTHORIZED, ex.getReason() == null ? "Please log in" : ex.getReason());
            return false;
        }
        request.setAttribute("authUser", actor);

        if (path.startsWith("/api/staff") && actor.getRole() != UserRole.ADMIN) {
            deny(response, HttpStatus.FORBIDDEN, "Admin access is required");
            return false;
        }
        if (actor.getRole() == UserRole.CUSTOMER && !customerAllowed(path, method)) {
            deny(response, HttpStatus.FORBIDDEN, "Staff access is required for this action");
            return false;
        }
        return true;
    }

    private boolean isPublic(String path, String method) {
        if (path.equals("/api/auth/login") || path.equals("/api/auth/register") || path.equals("/api/auth/bootstrap-admin")) {
            return "POST".equals(method);
        }
        if (path.equals("/api/hello")) {
            return true;
        }
        if ("GET".equals(method) && (path.equals("/api/tables") || path.startsWith("/api/tables/"))) {
            return true;
        }
        return "GET".equals(method) && path.startsWith("/api/availability");
    }

    private boolean customerAllowed(String path, String method) {
        if (path.equals("/api/auth/me") && "GET".equals(method)) {
            return true;
        }
        if (path.equals("/api/auth/logout") && "POST".equals(method)) {
            return true;
        }
        if (path.equals("/api/reservations") && "POST".equals(method)) {
            return true;
        }
        if (path.equals("/api/reservations/mine") && "GET".equals(method)) {
            return true;
        }
        return path.matches("/api/reservations/\\d+") && ("PUT".equals(method) || "DELETE".equals(method));
    }

    private void deny(HttpServletResponse response, HttpStatus status, String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType("application/json");
        String safe = message.replace("\\", "").replace("\"", "'");
        response.getWriter().write("{\"message\":\"" + safe + "\"}");
    }
}
