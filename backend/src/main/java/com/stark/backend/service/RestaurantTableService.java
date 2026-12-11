package com.stark.backend.service;

import com.stark.backend.dto.restaurant.TableRequest;
import com.stark.backend.dto.restaurant.TableResponse;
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
import java.util.ArrayList;
import java.util.List;

@Service
public class RestaurantTableService {

    private final RestaurantTableRepository tableRepository;
    private final ReservationRepository reservationRepository;
    private final TableAllocationService allocationService;

    public RestaurantTableService(
            RestaurantTableRepository tableRepository,
            ReservationRepository reservationRepository,
            TableAllocationService allocationService) {
        this.tableRepository = tableRepository;
        this.reservationRepository = reservationRepository;
        this.allocationService = allocationService;
    }

    @Transactional(readOnly = true)
    public List<TableResponse> listTables() {
        ArrayList<TableResponse> result = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (RestaurantTable table : allocationService.buildFloorPlanSnapshot()) {
            TableResponse dto = TableResponse.from(table);
            attachActiveReservation(dto, table, today);
            result.add(dto);
        }
        return result;
    }

    @Transactional(readOnly = true)
    public TableResponse getTable(Long id) {
        RestaurantTable table = tableRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Table not found"));
        TableResponse dto = TableResponse.from(table);
        attachActiveReservation(dto, table, LocalDate.now());
        return dto;
    }

    @Transactional
    public TableResponse createTable(TableRequest request) {
        rejectManualOccupancy(request.getStatus());
        ensureUniqueNumber(request.getTableNumber(), null);
        RestaurantTable table = new RestaurantTable();
        applyRequest(table, request);
        return TableResponse.from(tableRepository.save(table));
    }

    @Transactional
    public TableResponse updateTable(Long id, TableRequest request) {
        RestaurantTable table = tableRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Table not found"));
        ensureUniqueNumber(request.getTableNumber(), id);
        assertStatusTransition(table, request.getStatus());
        applyRequest(table, request);
        return TableResponse.from(tableRepository.save(table));
    }

    private void ensureUniqueNumber(int tableNumber, Long currentId) {
        RestaurantTable existing = allocationService.tableNumberLookup().get(tableNumber);
        if (existing != null && (currentId == null || !existing.getId().equals(currentId))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Table number is already in use");
        }
    }

    private void rejectManualOccupancy(TableStatus status) {
        if (status == TableStatus.OCCUPIED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "New tables must start as AVAILABLE, CLEANING, or INACTIVE");
        }
    }

    private void assertStatusTransition(RestaurantTable table, TableStatus to) {
        TableStatus from = table.getStatus();
        if (from == to) {
            return;
        }
        if (to == TableStatus.OCCUPIED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Seat a reservation to mark a table occupied");
        }
        if (from == TableStatus.OCCUPIED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Check out guests before changing an occupied table");
        }
        if (from == TableStatus.CLEANING && to != TableStatus.AVAILABLE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A cleaning table can only be marked available");
        }
        if (to == TableStatus.INACTIVE && from != TableStatus.AVAILABLE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only an available table can be marked inactive");
        }
        if (to == TableStatus.INACTIVE && hasActiveReservation(table)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cancel the reservation before making this table inactive");
        }
        if (from == TableStatus.INACTIVE && to != TableStatus.AVAILABLE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An inactive table can only be marked available");
        }
    }

    private boolean hasActiveReservation(RestaurantTable table) {
        return reservationRepository.findByReservationDateOrderByStartTimeAsc(LocalDate.now()).stream()
                .anyMatch(r -> r.getTable() != null
                        && r.getTable().getId().equals(table.getId())
                        && r.getStatus() != ReservationStatus.CANCELLED
                        && r.getStatus() != ReservationStatus.COMPLETED
                        && r.getStatus() != ReservationStatus.NO_SHOW);
    }

    private void applyRequest(RestaurantTable table, TableRequest request) {
        table.setTableNumber(request.getTableNumber());
        table.setCapacity(request.getCapacity());
        table.setLocation(request.getLocation());
        table.setStatus(request.getStatus());
        table.setGridRow(request.getGridRow());
        table.setGridCol(request.getGridCol());
    }

    private void attachActiveReservation(TableResponse dto, RestaurantTable table, LocalDate date) {
        List<Reservation> today = reservationRepository.findByReservationDateOrderByStartTimeAsc(date);
        for (Reservation reservation : today) {
            if (reservation.getTable() != null
                    && reservation.getTable().getId().equals(table.getId())
                    && reservation.getStatus() != ReservationStatus.CANCELLED
                    && reservation.getStatus() != ReservationStatus.COMPLETED
                    && reservation.getStatus() != ReservationStatus.NO_SHOW) {
                dto.setActiveReservationId(reservation.getId());
                dto.setActiveReservationCustomer(reservation.getGuestName());
                if (reservation.getStatus() == ReservationStatus.PENDING
                        || reservation.getStatus() == ReservationStatus.CONFIRMED) {
                    dto.setBookingHold(true);
                }
                return;
            }
        }
    }

    @Transactional
    public void markReservedIfAvailable(RestaurantTable table) {
        if (table.getStatus() == TableStatus.INACTIVE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Table is inactive");
        }
    }

    @Transactional
    public void refreshTableStatusAfterCancel(RestaurantTable table) {
        // A confirmed booking does not change the physical table status.
        // Occupied and cleaning are changed only by seating and checkout.
        if (table.getStatus() == TableStatus.OCCUPIED) {
            return;
        }
    }
}