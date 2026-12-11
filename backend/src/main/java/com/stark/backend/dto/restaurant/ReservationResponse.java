package com.stark.backend.dto.restaurant;

import com.stark.backend.entity.BookingSource;
import com.stark.backend.entity.Reservation;
import com.stark.backend.entity.ReservationStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

public class ReservationResponse {

    private Long id;
    private String reservationCode;
    private String customerName;
    private String phone;
    private int guestCount;
    private LocalDate reservationDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private ReservationStatus status;
    private BookingSource bookingSource;
    private Long customerId;
    private Long tableId;
    private Integer tableNumber;
    private String specialRequests;
    private Instant createdAt;
    private boolean waitlistSuggested;

    public static ReservationResponse from(Reservation reservation) {
        ReservationResponse dto = new ReservationResponse();
        dto.id = reservation.getId();
        dto.reservationCode = reservation.getReservationCode();
        dto.customerName = reservation.getGuestName();
        dto.phone = reservation.getGuestPhone();
        dto.guestCount = reservation.getGuestCount();
        dto.reservationDate = reservation.getReservationDate();
        dto.startTime = reservation.getStartTime();
        dto.endTime = reservation.getEndTime();
        dto.status = reservation.getStatus();
        dto.bookingSource = reservation.getBookingSource();
        dto.specialRequests = reservation.getSpecialRequests();
        dto.createdAt = reservation.getCreatedAt();
        if (reservation.getCustomer() != null) {
            dto.customerId = reservation.getCustomer().getId();
        }
        if (reservation.getTable() != null) {
            dto.tableId = reservation.getTable().getId();
            dto.tableNumber = reservation.getTable().getTableNumber();
        }
        return dto;
    }

    public Long getId() {
        return id;
    }

    public String getReservationCode() {
        return reservationCode;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getPhone() {
        return phone;
    }

    public int getGuestCount() {
        return guestCount;
    }

    public LocalDate getReservationDate() {
        return reservationDate;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public BookingSource getBookingSource() {
        return bookingSource;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public Long getTableId() {
        return tableId;
    }

    public Integer getTableNumber() {
        return tableNumber;
    }

    public String getSpecialRequests() {
        return specialRequests;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public boolean isWaitlistSuggested() {
        return waitlistSuggested;
    }

    public void setWaitlistSuggested(boolean waitlistSuggested) {
        this.waitlistSuggested = waitlistSuggested;
    }
}