package com.stark.backend.service;

import com.stark.backend.dto.restaurant.ReservationResponse;
import com.stark.backend.entity.Reservation;
import com.stark.backend.entity.ReservationStatus;
import com.stark.backend.entity.RestaurantTable;
import com.stark.backend.entity.TableStatus;
import com.stark.backend.repository.ReservationRepository;
import com.stark.backend.repository.RestaurantTableRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;

@Service
public class SeatingService {

    private final ReservationRepository reservationRepository;
    private final RestaurantTableRepository tableRepository;
    private final TableAllocationService allocationService;
    private final RestaurantTableService tableService;

    public SeatingService(
            ReservationRepository reservationRepository,
            RestaurantTableRepository tableRepository,
            TableAllocationService allocationService,
            RestaurantTableService tableService) {
        this.reservationRepository = reservationRepository;
        this.tableRepository = tableRepository;
        this.allocationService = allocationService;
        this.tableService = tableService;
    }

    @Transactional
    public ReservationResponse assignTable(Long reservationId, Long tableId) {
        Reservation reservation = findActiveReservation(reservationId);
        LocalTime endTime = reservation.getEndTime();
        allocationService.assertTableAssignable(
                tableId,
                reservation.getGuestCount(),
                reservation.getReservationDate(),
                reservation.getStartTime(),
                endTime,
                reservationId);

        RestaurantTable previous = reservation.getTable();
        RestaurantTable table = tableRepository.lockById(tableId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Table not found"));
        allocationService.assertTableAssignable(
                table.getId(),
                reservation.getGuestCount(),
                reservation.getReservationDate(),
                reservation.getStartTime(),
                endTime,
                reservationId);

        reservation.setTable(table);
        if (reservation.getStatus() == ReservationStatus.PENDING) {
            reservation.setStatus(ReservationStatus.CONFIRMED);
        }
        tableService.markReservedIfAvailable(table);
        if (previous != null && !previous.getId().equals(tableId)) {
            tableService.refreshTableStatusAfterCancel(previous);
        }
        return ReservationResponse.from(reservationRepository.save(reservation));
    }

    @Transactional
    public ReservationResponse seatGuests(Long reservationId) {
        Reservation reservation = findActiveReservation(reservationId);
        if (reservation.getTable() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Assign a table before seating guests");
        }
        RestaurantTable table = reservation.getTable();
        if (table.getStatus() == TableStatus.OCCUPIED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Table is already occupied");
        }
        reservation.setStatus(ReservationStatus.SEATED);
        table.setStatus(TableStatus.OCCUPIED);
        tableRepository.save(table);
        return ReservationResponse.from(reservationRepository.save(reservation));
    }

    @Transactional
    public ReservationResponse checkout(Long reservationId) {
        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reservation not found"));
        if (reservation.getStatus() != ReservationStatus.SEATED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only seated reservations can be checked out");
        }
        reservation.setStatus(ReservationStatus.COMPLETED);
        if (reservation.getTable() != null) {
            reservation.getTable().setStatus(TableStatus.CLEANING);
            tableRepository.save(reservation.getTable());
        }
        return ReservationResponse.from(reservationRepository.save(reservation));
    }

    private Reservation findActiveReservation(Long reservationId) {
        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reservation not found"));
        if (reservation.getStatus() == ReservationStatus.CANCELLED
                || reservation.getStatus() == ReservationStatus.COMPLETED
                || reservation.getStatus() == ReservationStatus.NO_SHOW) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Reservation is no longer active");
        }
        return reservation;
    }
}