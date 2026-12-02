// inventory/controller/InventoryController.java
package com.ticketbook.inventory.controller;

import com.ticketbook.inventory.dto.InventoryDtos.SeatMapResponse;
import com.ticketbook.inventory.service.SeatInventoryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class InventoryController {

    private final SeatInventoryService inventory;

    public InventoryController(SeatInventoryService inventory) {
        this.inventory = inventory;
    }

    @GetMapping("/shows/{showId}/seats")
    public SeatMapResponse seatMap(@PathVariable Long showId) {
        return inventory.getSeatMap(showId);
    }
}