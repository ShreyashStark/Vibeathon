package com.stark.backend.service;

import com.stark.backend.entity.ReservationStatus;
import com.stark.backend.entity.RestaurantTable;
import com.stark.backend.entity.TableStatus;
import com.stark.backend.repository.ReservationRepository;
import com.stark.backend.repository.RestaurantTableRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * In-memory Java collections drive allocation logic; PostgreSQL remains the source of truth.
 */
@Service
public class TableAllocationService {

    private static final List<ReservationStatus> INACTIVE = List.of(
            ReservationStatus.CANCELLED,
            ReservationStatus.COMPLETED,
            ReservationStatus.NO_SHOW
    );

    private final RestaurantTableRepository tableRepository;
    private final ReservationRepository reservationRepository;

    public TableAllocationService(
            RestaurantTableRepository tableRepository,
            ReservationRepository reservationRepository) {
        this.tableRepository = tableRepository;
        this.reservationRepository = reservationRepository;
    }

    public ArrayList<RestaurantTable> buildFloorPlanSnapshot() {
        ArrayList<RestaurantTable> floorPlan = new ArrayList<>(tableRepository.findAllByOrderByTableNumberAsc());
        floorPlan.sort(Comparator.comparingInt(RestaurantTable::getTableNumber));
        return floorPlan;
    }

    public Map<Long, RestaurantTable> tableLookupMap() {
        HashMap<Long, RestaurantTable> map = new HashMap<>();
        for (RestaurantTable table : tableRepository.findAll()) {
            map.put(table.getId(), table);
        }
        return map;
    }

    public Optional<RestaurantTable> findBestTable(
            int guestCount,
            LocalDate date,
            LocalTime startTime,
            LocalTime endTime,
            Long excludeReservationId) {

        ArrayList<RestaurantTable> candidates = suitableTables(
                guestCount, date, startTime, endTime, excludeReservationId);
        if (candidates.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(candidates.get(0));
    }

    public ArrayList<RestaurantTable> suitableTables(
            int guestCount,
            LocalDate date,
            LocalTime startTime,
            LocalTime endTime,
            Long excludeReservationId) {

        ArrayList<RestaurantTable> floor = buildFloorPlanSnapshot();
        HashMap<Long, RestaurantTable> byId = new HashMap<>();
        for (RestaurantTable table : floor) {
            byId.put(table.getId(), table);
        }

        ArrayList<RestaurantTable> candidates = new ArrayList<>();
        for (RestaurantTable table : floor) {
            RestaurantTable current = byId.get(table.getId());
            if (current.getCapacity() < guestCount) {
                continue;
            }
            if (current.getStatus() == TableStatus.INACTIVE) {
                continue;
            }
            if (blockedRightNow(current.getStatus(), date, startTime, endTime)) {
                continue;
            }
            if (hasOverlap(current.getId(), date, startTime, endTime, excludeReservationId)) {
                continue;
            }
            candidates.add(current);
        }
        candidates.sort(Comparator.comparingInt(RestaurantTable::getCapacity));
        return candidates;
    }

    public Map<Integer, RestaurantTable> tableNumberLookup() {
        HashMap<Integer, RestaurantTable> byNumber = new HashMap<>();
        for (RestaurantTable table : buildFloorPlanSnapshot()) {
            byNumber.put(table.getTableNumber(), table);
        }
        return byNumber;
    }

    public void assertTableAssignable(
            Long tableId,
            int guestCount,
            LocalDate date,
            LocalTime startTime,
            LocalTime endTime,
            Long excludeReservationId) {

        RestaurantTable table = tableRepository.findById(tableId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Table not found"));

        if (table.getStatus() == TableStatus.INACTIVE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Table is inactive");
        }
        if (blockedRightNow(table.getStatus(), date, startTime, endTime)) {
            if (table.getStatus() == TableStatus.CLEANING) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Table is being cleaned");
            }
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Table is currently occupied");
        }
        if (table.getCapacity() < guestCount) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Table capacity is too small for this party");
        }
        if (hasOverlap(tableId, date, startTime, endTime, excludeReservationId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This table already has a reservation at that time");
        }
    }

    public boolean hasOverlap(
            Long tableId,
            LocalDate date,
            LocalTime startTime,
            LocalTime endTime,
            Long excludeReservationId) {
        return !reservationRepository.findOverlapping(
                tableId, date, startTime, endTime, excludeReservationId, INACTIVE).isEmpty();
    }

    /**
     * A table that is occupied or being cleaned right now can still be booked for a later slot.
     */
    public boolean blockedRightNow(TableStatus status, LocalDate date, LocalTime start, LocalTime end) {
        if (status != TableStatus.OCCUPIED && status != TableStatus.CLEANING) {
            return false;
        }
        if (!date.equals(LocalDate.now())) {
            return false;
        }
        LocalTime now = LocalTime.now();
        return !start.isAfter(now) && end.isAfter(now);
    }

    public String slotLabel(RestaurantTable table, LocalDate date, LocalTime start, LocalTime end, Long excludeReservationId) {
        if (table.getStatus() == TableStatus.CLEANING && blockedRightNow(table.getStatus(), date, start, end)) {
            return "CLEANING";
        }
        if (table.getStatus() == TableStatus.OCCUPIED && blockedRightNow(table.getStatus(), date, start, end)) {
            return "OCCUPIED";
        }
        if (hasOverlap(table.getId(), date, start, end, excludeReservationId)) {
            return "RESERVED";
        }
        return "AVAILABLE";
    }

    public LinkedList<Long> fifoWaitlistIds(List<Long> waitingIdsInOrder) {
        LinkedList<Long> queue = new LinkedList<>();
        queue.addAll(waitingIdsInOrder);
        return queue;
    }
}