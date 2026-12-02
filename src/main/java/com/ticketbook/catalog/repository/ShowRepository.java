package com.ticketbook.catalog.repository;

import com.ticketbook.catalog.entity.Show;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface ShowRepository extends JpaRepository<Show, Long>, JpaSpecificationExecutor<Show> {

    // Two ranges overlap when each starts before the other ends.
    // Back-to-back shows (end == next start) are allowed.
    @Query("""
           select count(s) > 0 from Show s
           where s.screen.id = :screenId
             and s.startTime < :end
             and s.endTime > :start
           """)
    boolean existsOverlap(@Param("screenId") Long screenId,
                          @Param("start") Instant start,
                          @Param("end") Instant end);

    // Fetch everything the response needs in one query (avoids N+1)
    @Override
    @EntityGraph(attributePaths = {"movie", "screen", "screen.theatre", "screen.theatre.city"})
    Page<Show> findAll(Specification<Show> spec, Pageable pageable);

    // Loads a show with everything the seat map header needs, in one query
    @Query("""
           select s from Show s
           join fetch s.movie
           join fetch s.screen sc
           join fetch sc.theatre
           where s.id = :id
           """)
    Optional<Show> findDetailsById(@Param("id") Long id);
}