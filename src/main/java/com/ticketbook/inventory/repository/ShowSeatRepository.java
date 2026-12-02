// inventory/repository/ShowSeatRepository.java
package com.ticketbook.inventory.repository;

import com.ticketbook.inventory.entity.ShowSeat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface ShowSeatRepository extends JpaRepository<ShowSeat, Long> {

    // One query for the whole seat map, seats already sorted A1, A2, ... B1, B2 ...
    @Query("""
           select ss from ShowSeat ss
           join fetch ss.seat se
           where ss.show.id = :showId
           order by se.rowLabel, se.seatNumber
           """)
    List<ShowSeat> findSeatMap(@Param("showId") Long showId);

    // Creates every seat row for a show in ONE statement (a 1,000-seat hall = 1 query, not 1,000)
    @Modifying
    @Query(value = """
           INSERT INTO show_seats (show_id, seat_id, status, price, version)
           SELECT CAST(:showId AS bigint), s.id, 'AVAILABLE',
                  CASE WHEN s.seat_type = 'PREMIUM'
                       THEN ROUND(CAST(:basePrice AS numeric) * CAST(:premiumMultiplier AS numeric), 2)
                       ELSE ROUND(CAST(:basePrice AS numeric), 2)
                  END,
                  0
           FROM seats s
           WHERE s.screen_id = :screenId
           """, nativeQuery = true)
    int generateForShow(@Param("showId") Long showId,
                        @Param("screenId") Long screenId,
                        @Param("basePrice") BigDecimal basePrice,
                        @Param("premiumMultiplier") BigDecimal premiumMultiplier);
}