package com.stark.backend.dto.restaurant;

import com.stark.backend.entity.TableStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class TableRequest {

    @Min(1)
    @Max(99)
    private int tableNumber;

    @Min(1)
    @Max(20)
    private int capacity;

    @Size(max = 40, message = "Location must be at most 40 characters")
    private String location;

    @NotNull
    private TableStatus status;

    @Min(0)
    @Max(10)
    private int gridRow;

    @Min(0)
    @Max(10)
    private int gridCol;

    public int getTableNumber() {
        return tableNumber;
    }

    public void setTableNumber(int tableNumber) {
        this.tableNumber = tableNumber;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public TableStatus getStatus() {
        return status;
    }

    public void setStatus(TableStatus status) {
        this.status = status;
    }

    public int getGridRow() {
        return gridRow;
    }

    public void setGridRow(int gridRow) {
        this.gridRow = gridRow;
    }

    public int getGridCol() {
        return gridCol;
    }

    public void setGridCol(int gridCol) {
        this.gridCol = gridCol;
    }
}