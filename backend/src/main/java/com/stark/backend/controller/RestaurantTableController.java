package com.stark.backend.controller;

import com.stark.backend.dto.restaurant.TableRequest;
import com.stark.backend.dto.restaurant.TableResponse;
import com.stark.backend.service.RestaurantTableService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/tables")
public class RestaurantTableController {

    private final RestaurantTableService tableService;

    public RestaurantTableController(RestaurantTableService tableService) {
        this.tableService = tableService;
    }

    @GetMapping
    public List<TableResponse> list() {
        return tableService.listTables();
    }

    @GetMapping("/{id}")
    public TableResponse get(@PathVariable Long id) {
        return tableService.getTable(id);
    }

    @PostMapping
    public TableResponse create(@Valid @RequestBody TableRequest request) {
        return tableService.createTable(request);
    }

    @PutMapping("/{id}")
    public TableResponse update(@PathVariable Long id, @Valid @RequestBody TableRequest request) {
        return tableService.updateTable(id, request);
    }
}