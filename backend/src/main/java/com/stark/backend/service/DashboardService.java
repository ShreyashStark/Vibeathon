package com.stark.backend.service;

import com.stark.backend.dto.restaurant.DashboardSummary;
import com.stark.backend.entity.ReservationStatus;
import com.stark.backend.entity.TableStatus;
import com.stark.backend.entity.WaitlistStatus;
import com.stark.backend.repository.ReservationRepository;
import com.stark.backend.repository.RestaurantTableRepository;
import com.stark.backend.repository.WaitingListRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class DashboardService {

    private static final List<ReservationStatus> INACTIVE = List.of(
            ReservationStatus.CANCELLED,
            ReservationStatus.COMPLETED,
            ReservationStatus.NO_SHOW
    );

    private final RestaurantTableRepository tableRepository;
    private final WaitingListRepository waitlistRepository;
    private final ReservationRepository reservationRepository;

    public DashboardService(
            RestaurantTableRepository tableRepository,
            WaitingListRepository waitlistRepository,
            ReservationRepository reservationRepository) {
        this.tableRepository = tableRepository;
        this.waitlistRepository = waitlistRepository;
        this.reservationRepository = reservationRepository;
    }

    @Transactional(readOnly = true)
    public DashboardSummary getSummary() {
        DashboardSummary summary = new DashboardSummary();
        summary.setTotalTables(tableRepository.count());
        long heldTables = reservationRepository.countDistinctTablesOnDate(
                LocalDate.now(),
                List.of(ReservationStatus.PENDING, ReservationStatus.CONFIRMED));
        long available = tableRepository.countByStatus(TableStatus.AVAILABLE);
        summary.setAvailableTables(Math.max(0, available - heldTables));
        summary.setReservedTables(heldTables);
        summary.setOccupiedTables(tableRepository.countByStatus(TableStatus.OCCUPIED));
        summary.setCleaningTables(tableRepository.countByStatus(TableStatus.CLEANING));
        summary.setWaitingCustomers(waitlistRepository.countByStatus(WaitlistStatus.WAITING));
        summary.setTodaysReservations(
                reservationRepository.countByReservationDateAndStatusNotIn(LocalDate.now(), INACTIVE));
        return summary;
    }
}