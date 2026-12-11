package com.stark.backend.repository;

import com.stark.backend.entity.Reservation;
import com.stark.backend.entity.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    List<Reservation> findByReservationDateOrderByStartTimeAsc(LocalDate date);

    List<Reservation> findAllByOrderByReservationDateDescStartTimeDesc();

    @Query("""
            SELECT r FROM Reservation r
            WHERE r.table.id = :tableId
            AND r.status NOT IN :inactiveStatuses
            AND r.reservationDate = :date
            AND r.startTime < :endTime
            AND r.endTime > :startTime
            AND (:excludeId IS NULL OR r.id <> :excludeId)
            """)
    List<Reservation> findOverlapping(
            @Param("tableId") Long tableId,
            @Param("date") LocalDate date,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime,
            @Param("excludeId") Long excludeId,
            @Param("inactiveStatuses") List<ReservationStatus> inactiveStatuses
    );

    long countByReservationDateAndStatusNotIn(LocalDate date, List<ReservationStatus> inactiveStatuses);

    List<Reservation> findByCustomer_IdOrderByReservationDateDescStartTimeDesc(Long customerId);

    @Query("""
            SELECT COUNT(DISTINCT r.table.id) FROM Reservation r
            WHERE r.reservationDate = :date
            AND r.table IS NOT NULL
            AND r.status IN :statuses
            """)
    long countDistinctTablesOnDate(
            @Param("date") LocalDate date,
            @Param("statuses") List<ReservationStatus> statuses
    );
}