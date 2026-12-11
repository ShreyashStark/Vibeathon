package com.stark.backend.controller;

import com.stark.backend.dto.RegisterRequest;
import com.stark.backend.dto.UserResponse;
import com.stark.backend.service.AccountService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Staff accounts. The interceptor allows this path only for administrators.
 */
@RestController
@RequestMapping("/api/staff")
public class StaffController {

    private final AccountService accountService;

    public StaffController(AccountService accountService) {
        this.accountService = accountService;
    }

    @PostMapping
    public ResponseEntity<UserResponse> create(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(UserResponse.from(accountService.createStaff(request)));
    }
}
