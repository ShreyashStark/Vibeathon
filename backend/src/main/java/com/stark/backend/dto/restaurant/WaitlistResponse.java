package com.stark.backend.dto.restaurant;

import com.stark.backend.entity.WaitingList;
import com.stark.backend.entity.WaitlistStatus;

import java.time.Instant;
import java.time.LocalDateTime;

public class WaitlistResponse {

    private Long id;
    private String customerName;
    private String phone;
    private int guestCount;
    private int queuePosition;
    private LocalDateTime arrivalTime;
    private WaitlistStatus status;
    private Instant createdAt;

    public static WaitlistResponse from(WaitingList entry) {
        WaitlistResponse dto = new WaitlistResponse();
        dto.id = entry.getId();
        dto.customerName = entry.getGuestName();
        dto.phone = entry.getGuestPhone();
        dto.guestCount = entry.getGuestCount();
        dto.queuePosition = entry.getQueuePosition();
        dto.arrivalTime = entry.getArrivalTime();
        dto.status = entry.getStatus();
        dto.createdAt = entry.getCreatedAt();
        return dto;
    }

    public Long getId() {
        return id;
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

    public int getQueuePosition() {
        return queuePosition;
    }

    public LocalDateTime getArrivalTime() {
        return arrivalTime;
    }

    public WaitlistStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
