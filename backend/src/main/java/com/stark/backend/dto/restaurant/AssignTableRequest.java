package com.stark.backend.dto.restaurant;

import jakarta.validation.constraints.NotNull;

public class AssignTableRequest {

    @NotNull
    private Long tableId;

    public Long getTableId() {
        return tableId;
    }

    public void setTableId(Long tableId) {
        this.tableId = tableId;
    }
}