package com.stark.backend.dto.restaurant;

import java.util.ArrayList;
import java.util.List;

public class AvailabilityResponse {

    private TableResponse recommended;
    private List<TableResponse> options = new ArrayList<>();

    public TableResponse getRecommended() {
        return recommended;
    }

    public void setRecommended(TableResponse recommended) {
        this.recommended = recommended;
    }

    public List<TableResponse> getOptions() {
        return options;
    }

    public void setOptions(List<TableResponse> options) {
        this.options = options;
    }
}
