// catalog/repository/ScreenRepository.java
package com.ticketbook.catalog.repository;

import com.ticketbook.catalog.entity.Screen;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScreenRepository extends JpaRepository<Screen, Long> {
    boolean existsByTheatreIdAndNameIgnoreCase(Long theatreId, String name);
}
