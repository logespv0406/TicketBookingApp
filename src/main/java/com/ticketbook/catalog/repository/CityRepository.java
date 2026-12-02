// catalog/repository/CityRepository.java
package com.ticketbook.catalog.repository;

import com.ticketbook.catalog.entity.City;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CityRepository extends JpaRepository<City, Long> {
    boolean existsByNameIgnoreCase(String name);
    List<City> findAllByOrderByNameAsc();
}