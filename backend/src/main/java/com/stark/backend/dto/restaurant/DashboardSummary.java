package com.stark.backend.dto.restaurant;

public class DashboardSummary {

    private long totalTables;
    private long availableTables;
    private long reservedTables;
    private long occupiedTables;
    private long cleaningTables;
    private long waitingCustomers;
    private long todaysReservations;

    public long getTotalTables() {
        return totalTables;
    }

    public void setTotalTables(long totalTables) {
        this.totalTables = totalTables;
    }

    public long getAvailableTables() {
        return availableTables;
    }

    public void setAvailableTables(long availableTables) {
        this.availableTables = availableTables;
    }

    public long getReservedTables() {
        return reservedTables;
    }

    public void setReservedTables(long reservedTables) {
        this.reservedTables = reservedTables;
    }

    public long getOccupiedTables() {
        return occupiedTables;
    }

    public void setOccupiedTables(long occupiedTables) {
        this.occupiedTables = occupiedTables;
    }

    public long getCleaningTables() {
        return cleaningTables;
    }

    public void setCleaningTables(long cleaningTables) {
        this.cleaningTables = cleaningTables;
    }

    public long getWaitingCustomers() {
        return waitingCustomers;
    }

    public void setWaitingCustomers(long waitingCustomers) {
        this.waitingCustomers = waitingCustomers;
    }

    public long getTodaysReservations() {
        return todaysReservations;
    }

    public void setTodaysReservations(long todaysReservations) {
        this.todaysReservations = todaysReservations;
    }
}