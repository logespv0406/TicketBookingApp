// catalog/service/CatalogQueryService.java
package com.ticketbook.catalog.service;

import com.ticketbook.catalog.dto.CatalogDtos.*;
import com.ticketbook.catalog.dto.PageResponse;
import com.ticketbook.catalog.entity.Show;
import com.ticketbook.catalog.repository.*;
import com.ticketbook.common.exception.NotFoundException;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class CatalogQueryService {

    // "Date" filters are interpreted in the cinema's local time
    private static final ZoneId LOCAL_ZONE = ZoneId.of("Asia/Kolkata");
    private static final int MAX_PAGE_SIZE = 50;

    private final CityRepository cities;
    private final TheatreRepository theatres;
    private final MovieRepository movies;
    private final ShowRepository shows;

    public CatalogQueryService(CityRepository cities, TheatreRepository theatres,
                               MovieRepository movies, ShowRepository shows) {
        this.cities = cities;
        this.theatres = theatres;
        this.movies = movies;
        this.shows = shows;
    }

    public List<CityResponse> listCities() {
        return cities.findAllByOrderByNameAsc().stream().map(CatalogMapper::toResponse).toList();
    }

    public List<TheatreResponse> listTheatres(Long cityId) {
        if (!cities.existsById(cityId)) {
            throw new NotFoundException("City not found");
        }
        return theatres.findByCityIdOrderByName(cityId).stream().map(CatalogMapper::toResponse).toList();
    }

    public PageResponse<MovieResponse> searchMovies(String search, int page, int size) {
        String term = search == null ? "" : search.trim();
        Pageable pageable = pageable(page, size, Sort.by("title"));
        return PageResponse.from(
                movies.findByActiveTrueAndTitleContainingIgnoreCase(term, pageable)
                        .map(CatalogMapper::toResponse));
    }

    public MovieResponse getMovie(Long id) {
        return movies.findById(id)
                .filter(m -> m.isActive())
                .map(CatalogMapper::toResponse)
                .orElseThrow(() -> new NotFoundException("Movie not found"));
    }

    public PageResponse<ShowResponse> browseShows(Long movieId, String city, LocalDate date, int page, int size) {
        LocalDate day = (date != null) ? date : LocalDate.now(LOCAL_ZONE);
        Instant dayStart = day.atStartOfDay(LOCAL_ZONE).toInstant();
        Instant dayEnd = day.plusDays(1).atStartOfDay(LOCAL_ZONE).toInstant();
        // never list shows that have already started
        Instant from = dayStart.isAfter(Instant.now()) ? dayStart : Instant.now();

        Specification<Show> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            p.add(cb.greaterThanOrEqualTo(root.get("startTime"), from));
            p.add(cb.lessThan(root.get("startTime"), dayEnd));
            if (movieId != null) {
                p.add(cb.equal(root.get("movie").get("id"), movieId));
            }
            if (city != null && !city.isBlank()) {
                p.add(cb.equal(
                        cb.lower(root.get("screen").get("theatre").get("city").get("name")),
                        city.trim().toLowerCase()));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };

        Pageable pageable = pageable(page, size, Sort.by("startTime"));
        return PageResponse.from(shows.findAll(spec, pageable).map(CatalogMapper::toResponse));
    }

    private Pageable pageable(int page, int size, Sort sort) {
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE), sort);
    }
}
