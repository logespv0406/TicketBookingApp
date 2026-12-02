// inventory/dto/InventoryDtos.java
package com.ticketbook.inventory.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class InventoryDtos {
    private InventoryDtos() {}

    /** showSeatId is what the booking API will use in Week 4. */
    public record SeatDto(Long showSeatId, int number, String type, String status, BigDecimal price) {}

    public record SeatRowDto(String row, List<SeatDto> seats) {}

    public record SeatSummary(long total, long available, long locked, long booked) {}

    public record SeatMapResponse(Long showId, String movieTitle, String theatreName, String screenName,
                                  Instant startTime, BigDecimal basePrice,
                                  SeatSummary summary, List<SeatRowDto> rows) {}
}
