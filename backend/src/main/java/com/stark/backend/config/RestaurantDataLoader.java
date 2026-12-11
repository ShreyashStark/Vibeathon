package com.stark.backend.config;

import com.stark.backend.entity.RestaurantTable;
import com.stark.backend.entity.TableStatus;
import com.stark.backend.repository.RestaurantTableRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class RestaurantDataLoader implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(RestaurantDataLoader.class);

    private final RestaurantTableRepository tableRepository;

    public RestaurantDataLoader(RestaurantTableRepository tableRepository) {
        this.tableRepository = tableRepository;
    }

    @Override
    public void run(String... args) {
        if (tableRepository.count() > 0) {
            return;
        }
        log.info("Seeding sample restaurant tables");
        int[][] layout = {
                {1, 2, 0, 0}, {2, 2, 0, 1}, {3, 4, 0, 2}, {4, 4, 0, 3},
                {5, 6, 1, 0}, {6, 6, 1, 1}, {7, 2, 1, 2}, {8, 8, 2, 0},
                {9, 4, 2, 2}, {10, 2, 2, 3}, {11, 4, 3, 1}, {12, 6, 3, 2}
        };
        for (int[] spec : layout) {
            RestaurantTable table = new RestaurantTable();
            table.setTableNumber(spec[0]);
            table.setCapacity(spec[1]);
            table.setGridRow(spec[2]);
            table.setGridCol(spec[3]);
            table.setStatus(TableStatus.AVAILABLE);
            tableRepository.save(table);
        }
    }
}