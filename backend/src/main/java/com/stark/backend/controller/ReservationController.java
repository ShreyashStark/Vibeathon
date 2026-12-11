package com.stark.backend.controller;

import com.stark.backend.dto.restaurant.ReservationRequest;
import com.stark.backend.dto.restaurant.ReservationResponse;
import com.stark.backend.security.AuthActor;
import com.stark.backend.service.ReservationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @GetMapping
    public List<ReservationResponse> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return reservationService.listReservations(q, date);
    }

    @GetMapping("/mine")
    public List<ReservationResponse> mine(HttpServletRequest request) {
        return reservationService.mine(currentUser(request));
    }

    @GetMapping("/today")
    public List<ReservationResponse> today() {
        return reservationService.todaysReservations();
    }

    @GetMapping("/{id}")
    public ReservationResponse get(@PathVariable Long id) {
        return reservationService.getById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReservationResponse create(@Valid @RequestBody ReservationRequest request, HttpServletRequest http) {
        return reservationService.create(request, currentUser(http));
    }

    @PutMapping("/{id}")
    public ReservationResponse update(@PathVariable Long id, @Valid @RequestBody ReservationRequest request, HttpServletRequest http) {
        return reservationService.update(id, request, currentUser(http));
    }

    @DeleteMapping("/{id}")
    public ReservationResponse cancel(@PathVariable Long id, HttpServletRequest http) {
        return reservationService.cancel(id, currentUser(http));
    }

    private AuthActor currentUser(HttpServletRequest request) {
        Object user = request.getAttribute("authUser");
        if (user instanceof AuthActor account) {
            return account;
        }
        return null;
    }
}