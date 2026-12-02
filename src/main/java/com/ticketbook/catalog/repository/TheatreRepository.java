// catalog/repository/TheatreRepository.java
package com.ticketbook.catalog.repository;

import com.ticketbook.catalog.entity.Theatre;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TheatreRepository extends JpaRepository<Theatre, Long> {
    @EntityGraph(attributePaths = "city")
    List<Theatre> findByCityIdOrderByName(Long cityId);
}
