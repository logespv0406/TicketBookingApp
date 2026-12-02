// catalog/repository/MovieRepository.java
package com.ticketbook.catalog.repository;

import com.ticketbook.catalog.entity.Movie;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovieRepository extends JpaRepository<Movie, Long> {
    Page<Movie> findByActiveTrueAndTitleContainingIgnoreCase(String title, Pageable pageable);
}