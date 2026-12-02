// catalog/repository/SeatRepository.java
package com.ticketbook.catalog.repository;

import com.ticketbook.catalog.entity.Seat;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SeatRepository extends JpaRepository<Seat, Long> {
}