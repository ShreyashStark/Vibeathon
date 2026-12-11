package com.stark.backend.dto.restaurant;

import com.stark.backend.entity.RestaurantTable;
import com.stark.backend.entity.TableStatus;

public class TableResponse {

    private Long id;
    private int tableNumber;
    private int capacity;
    private String location;
    private TableStatus status;
    private int gridRow;
    private int gridCol;
    private boolean bookingHold;
    private String slotStatus;
    private Long activeReservationId;
    private String activeReservationCustomer;

    public static TableResponse from(RestaurantTable table) {
        TableResponse dto = new TableResponse();
        dto.id = table.getId();
        dto.tableNumber = table.getTableNumber();
        dto.capacity = table.getCapacity();
        dto.location = table.getLocation();
        dto.status = table.getStatus();
        dto.gridRow = table.getGridRow();
        dto.gridCol = table.getGridCol();
        return dto;
    }

    public Long getId() {
        return id;
    }

    public int getTableNumber() {
        return tableNumber;
    }

    public int getCapacity() {
        return capacity;
    }

    public String getLocation() {
        return location;
    }

    public TableStatus getStatus() {
        return status;
    }

    public boolean isBookingHold() {
        return bookingHold;
    }

    public void setBookingHold(boolean bookingHold) {
        this.bookingHold = bookingHold;
    }

    public String getSlotStatus() {
        return slotStatus;
    }

    public void setSlotStatus(String slotStatus) {
        this.slotStatus = slotStatus;
    }

    public int getGridRow() {
        return gridRow;
    }

    public int getGridCol() {
        return gridCol;
    }

    public Long getActiveReservationId() {
        return activeReservationId;
    }

    public void setActiveReservationId(Long activeReservationId) {
        this.activeReservationId = activeReservationId;
    }

    public String getActiveReservationCustomer() {
        return activeReservationCustomer;
    }

    public void setActiveReservationCustomer(String activeReservationCustomer) {
        this.activeReservationCustomer = activeReservationCustomer;
    }
}