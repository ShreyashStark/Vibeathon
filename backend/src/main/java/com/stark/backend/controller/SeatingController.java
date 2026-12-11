package com.stark.backend.controller;

import com.stark.backend.dto.restaurant.AssignTableRequest;
import com.stark.backend.dto.restaurant.ReservationResponse;
import com.stark.backend.service.SeatingService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/seating")
public class SeatingController {

    private final SeatingService seatingService;

    public SeatingController(SeatingService seatingService) {
        this.seatingService = seatingService;
    }

    @PostMapping("/assign/{reservationId}")
    public ReservationResponse assign(
            @PathVariable Long reservationId,
            @Valid @RequestBody AssignTableRequest request) {
        return seatingService.assignTable(reservationId, request.getTableId());
    }

    @PutMapping("/{reservationId}/seat")
    public ReservationResponse seat(@PathVariable Long reservationId) {
        return seatingService.seatGuests(reservationId);
    }

    @PutMapping("/{reservationId}/checkout")
    public ReservationResponse checkout(@PathVariable Long reservationId) {
        return seatingService.checkout(reservationId);
    }
}