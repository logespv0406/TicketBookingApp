// catalog/service/CatalogAdminService.java
package com.ticketbook.catalog.service;

import com.ticketbook.catalog.dto.CatalogDtos.*;
import com.ticketbook.catalog.entity.*;
import com.ticketbook.catalog.repository.*;
import com.ticketbook.common.exception.BadRequestException;
import com.ticketbook.common.exception.ConflictException;
import com.ticketbook.common.exception.NotFoundException;
import com.ticketbook.inventory.service.SeatInventoryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
public class CatalogAdminService {

    /** Cleaning / changeover time added after every show. */
    static final int BUFFER_MINUTES = 15;

    private final CityRepository cities;
    private final TheatreRepository theatres;
    private final ScreenRepository screens;
    private final SeatRepository seats;
    private final MovieRepository movies;
    private final ShowRepository shows;
    private final SeatInventoryService inventory;

    public CatalogAdminService(CityRepository cities, TheatreRepository theatres, ScreenRepository screens,
                               SeatRepository seats, MovieRepository movies, ShowRepository shows,
                               SeatInventoryService inventory) {
        this.cities = cities;
        this.theatres = theatres;
        this.screens = screens;
        this.seats = seats;
        this.movies = movies;
        this.shows = shows;
        this.inventory = inventory;
    }

    @Transactional
    public CityResponse createCity(CityRequest req) {
        String name = req.name().trim();
        if (cities.existsByNameIgnoreCase(name)) {
            throw new ConflictException("City already exists");
        }
        return CatalogMapper.toResponse(cities.save(new City(name, req.state().trim())));
    }

    @Transactional
    public TheatreResponse createTheatre(TheatreRequest req) {
        City city = cities.findById(req.cityId())
                .orElseThrow(() -> new NotFoundException("City not found"));
        Theatre saved = theatres.save(new Theatre(city, req.name().trim(), req.address().trim()));
        return CatalogMapper.toResponse(saved);
    }

    /** Creates the screen and generates its full seat grid (A1..A10, B1..B10, ...). */
    @Transactional
    public ScreenResponse createScreen(Long theatreId, ScreenRequest req) {
        Theatre theatre = theatres.findById(theatreId)
                .orElseThrow(() -> new NotFoundException("Theatre not found"));
        String name = req.name().trim();
        if (screens.existsByTheatreIdAndNameIgnoreCase(theatreId, name)) {
            throw new ConflictException("Screen name already used in this theatre");
        }

        Screen screen = screens.save(new Screen(theatre, name, req.rows() * req.seatsPerRow()));

        List<Seat> grid = new ArrayList<>(req.rows() * req.seatsPerRow());
        for (int r = 0; r < req.rows(); r++) {
            String rowLabel = String.valueOf((char) ('A' + r));
            // Last two rows are PREMIUM (only when the hall has at least 4 rows)
            SeatType type = (req.rows() >= 4 && r >= req.rows() - 2) ? SeatType.PREMIUM : SeatType.REGULAR;
            for (int n = 1; n <= req.seatsPerRow(); n++) {
                grid.add(new Seat(screen, rowLabel, n, type));
            }
        }
        seats.saveAll(grid);
        return CatalogMapper.toResponse(screen);
    }

    @Transactional
    public MovieResponse createMovie(MovieRequest req) {
        Movie movie = new Movie(req.title().trim(), req.description(), req.durationMinutes(),
                req.language().trim(), req.genre(), req.releaseDate(), req.posterUrl());
        return CatalogMapper.toResponse(movies.save(movie));
    }

    @Transactional
    public MovieResponse updateMovie(Long id, MovieRequest req) {
        Movie movie = movies.findById(id).orElseThrow(() -> new NotFoundException("Movie not found"));
        movie.update(req.title().trim(), req.description(), req.durationMinutes(),
                req.language().trim(), req.genre(), req.releaseDate(), req.posterUrl());
        return CatalogMapper.toResponse(movie);
    }

    @Transactional
    public ShowResponse createShow(ShowRequest req) {
        Movie movie = movies.findById(req.movieId())
                .filter(Movie::isActive)
                .orElseThrow(() -> new NotFoundException("Movie not found"));
        Screen screen = screens.findById(req.screenId())
                .orElseThrow(() -> new NotFoundException("Screen not found"));

        if (!req.startTime().isAfter(Instant.now())) {
            throw new BadRequestException("Show start time must be in the future");
        }

        Instant start = req.startTime();
        Instant end = start.plus(Duration.ofMinutes(movie.getDurationMinutes() + BUFFER_MINUTES));

        if (shows.existsOverlap(screen.getId(), start, end)) {
            throw new ConflictException("This screen already has a show in that time slot");
        }

        // saveAndFlush so the DB exclusion constraint fires here if two admins race
        Show saved = shows.saveAndFlush(new Show(movie, screen, start, end, req.basePrice()));

        // Same transaction: the show and all its seats are created together, or not at all
        inventory.generateForShow(saved.getId(), screen.getId(), req.basePrice());

        return CatalogMapper.toResponse(saved);
    }


}