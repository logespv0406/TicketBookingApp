// inventory/service/SeatInventoryService.java
package com.ticketbook.inventory.service;

import com.ticketbook.catalog.entity.Seat;
import com.ticketbook.catalog.entity.Show;
import com.ticketbook.catalog.repository.ShowRepository;
import com.ticketbook.common.exception.NotFoundException;
import com.ticketbook.inventory.dto.InventoryDtos.SeatDto;
import com.ticketbook.inventory.dto.InventoryDtos.SeatMapResponse;
import com.ticketbook.inventory.dto.InventoryDtos.SeatRowDto;
import com.ticketbook.inventory.dto.InventoryDtos.SeatSummary;
import com.ticketbook.inventory.entity.ShowSeat;
import com.ticketbook.inventory.repository.ShowSeatRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class SeatInventoryService {

    /** Premium seats cost 1.5x the show's base price. */
    public static final BigDecimal PREMIUM_MULTIPLIER = new BigDecimal("1.50");

    private final ShowSeatRepository showSeats;
    private final ShowRepository shows;

    public SeatInventoryService(ShowSeatRepository showSeats, ShowRepository shows) {
        this.showSeats = showSeats;
        this.shows = shows;
    }

    /** Joins the caller's transaction: if show creation fails, no orphan seats are left. */
    @Transactional
    public void generateForShow(Long showId, Long screenId, BigDecimal basePrice) {
        int created = showSeats.generateForShow(showId, screenId, basePrice, PREMIUM_MULTIPLIER);
        if (created == 0) {
            throw new IllegalStateException("Screen " + screenId + " has no seats to generate");
        }
    }

    @Transactional(readOnly = true)
    public SeatMapResponse getSeatMap(Long showId) {
        Show show = shows.findDetailsById(showId)
                .orElseThrow(() -> new NotFoundException("Show not found"));

        List<ShowSeat> all = showSeats.findSeatMap(showId);

        Map<String, List<SeatDto>> byRow = new LinkedHashMap<>();
        long available = 0;
        long locked = 0;
        long booked = 0;

        for (ShowSeat ss : all) {
            Seat seat = ss.getSeat();
            byRow.computeIfAbsent(seat.getRowLabel(), k -> new ArrayList<>())
                    .add(new SeatDto(ss.getId(), seat.getSeatNumber(),
                            seat.getSeatType().name(), ss.getStatus().name(), ss.getPrice()));
            switch (ss.getStatus()) {
                case AVAILABLE -> available++;
                case LOCKED -> locked++;
                case BOOKED -> booked++;
            }
        }

        List<SeatRowDto> rows = byRow.entrySet().stream()
                .map(e -> new SeatRowDto(e.getKey(), e.getValue()))
                .toList();

        return new SeatMapResponse(
                show.getId(),
                show.getMovie().getTitle(),
                show.getScreen().getTheatre().getName(),
                show.getScreen().getName(),
                show.getStartTime(),
                show.getBasePrice(),
                new SeatSummary(all.size(), available, locked, booked),
                rows);
    }
}