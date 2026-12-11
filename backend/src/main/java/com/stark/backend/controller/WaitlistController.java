package com.stark.backend.controller;

import com.stark.backend.dto.restaurant.ReservationResponse;
import com.stark.backend.dto.restaurant.WaitlistRequest;
import com.stark.backend.dto.restaurant.WaitlistResponse;
import com.stark.backend.security.AuthActor;
import com.stark.backend.service.WaitlistService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/waitlist")
public class WaitlistController {

    private final WaitlistService waitlistService;

    public WaitlistController(WaitlistService waitlistService) {
        this.waitlistService = waitlistService;
    }

    @GetMapping
    public List<WaitlistResponse> list() {
        return waitlistService.listWaiting();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WaitlistResponse add(@Valid @RequestBody WaitlistRequest request) {
        return waitlistService.add(request);
    }

    @PutMapping("/{id}/assign")
    public ReservationResponse assign(@PathVariable Long id, HttpServletRequest request) {
        Object actor = request.getAttribute("authUser");
        AuthActor staff = actor instanceof AuthActor account ? account : null;
        return waitlistService.assignTable(id, staff);
    }

    @DeleteMapping("/{id}")
    public WaitlistResponse cancel(@PathVariable Long id) {
        return waitlistService.cancel(id);
    }
}