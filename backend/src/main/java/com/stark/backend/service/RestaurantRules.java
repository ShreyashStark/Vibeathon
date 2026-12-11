package com.stark.backend.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Shared reservation window rules. Frontend mirrors these constants.
 */
public final class RestaurantRules {

    public static final LocalTime OPEN = LocalTime.of(11, 0);
    public static final LocalTime CLOSE = LocalTime.of(22, 0);

    private RestaurantRules() {
    }

    public static void validateSchedule(LocalDate date, LocalTime start, LocalTime end, boolean allowExistingPastSlot) {
        if (date.isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Reservation date cannot be in the past");
        }
        if (start.isBefore(OPEN) || !start.isBefore(CLOSE)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Reservation time must be between 11:00 and 22:00");
        }
        if (!end.isAfter(start)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "End time must be after start time");
        }
        if (end.isAfter(CLOSE)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Reservation must end by 22:00");
        }
        if (!allowExistingPastSlot
                && date.equals(LocalDate.now())
                && start.isBefore(LocalTime.now().minusMinutes(5))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Reservation time cannot be in the past");
        }
    }
}
