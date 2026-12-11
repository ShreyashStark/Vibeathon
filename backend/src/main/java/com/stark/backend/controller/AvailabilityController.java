package com.stark.backend.controller;

import com.stark.backend.dto.restaurant.AvailabilityResponse;
import com.stark.backend.dto.restaurant.TableResponse;
import com.stark.backend.entity.RestaurantTable;
import com.stark.backend.service.RestaurantRules;
import com.stark.backend.service.TableAllocationService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;

@RestController
@RequestMapping("/api/availability")
public class AvailabilityController {

    private final TableAllocationService allocationService;

    public AvailabilityController(TableAllocationService allocationService) {
        this.allocationService = allocationService;
    }

    @GetMapping
    public AvailabilityResponse search(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime startTime,
            @RequestParam int guestCount,
            @RequestParam(defaultValue = "120") int durationMinutes) {
        if (guestCount < 1 || guestCount > 20) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST, "Guest count must be between 1 and 20");
        }
        if (durationMinutes < 30 || durationMinutes > 180) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST, "Duration must be between 30 and 180 minutes");
        }
        LocalTime end = startTime.plusMinutes(durationMinutes);
        RestaurantRules.validateSchedule(date, startTime, end, false);

        ArrayList<RestaurantTable> tables = allocationService.buildFloorPlanSnapshot();
        tables.removeIf(table -> table.getCapacity() < guestCount || table.getStatus() == com.stark.backend.entity.TableStatus.INACTIVE);
        tables.sort(Comparator.comparingInt(RestaurantTable::getCapacity).thenComparingInt(RestaurantTable::getTableNumber));

        AvailabilityResponse response = new AvailabilityResponse();
        ArrayList<TableResponse> options = new ArrayList<>();
        TableResponse recommended = null;
        for (RestaurantTable table : tables) {
            TableResponse dto = TableResponse.from(table);
            dto.setSlotStatus(allocationService.slotLabel(table, date, startTime, end, null));
            dto.setActiveReservationCustomer(null);
            dto.setActiveReservationId(null);
            options.add(dto);
            if (recommended == null && "AVAILABLE".equals(dto.getSlotStatus())) {
                recommended = dto;
            }
        }
        response.setOptions(options);
        response.setRecommended(recommended);
        return response;
    }
}
