// catalog/controller/PublicCatalogController.java
package com.ticketbook.catalog.controller;

import com.ticketbook.catalog.dto.CatalogDtos.*;
import com.ticketbook.catalog.dto.PageResponse;
import com.ticketbook.catalog.service.CatalogQueryService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api")
public class PublicCatalogController {

    private final CatalogQueryService catalog;

    public PublicCatalogController(CatalogQueryService catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/cities")
    public List<CityResponse> cities() {
        return catalog.listCities();
    }

    @GetMapping("/cities/{cityId}/theatres")
    public List<TheatreResponse> theatres(@PathVariable Long cityId) {
        return catalog.listTheatres(cityId);
    }

    @GetMapping("/movies")
    public PageResponse<MovieResponse> movies(@RequestParam(required = false) String search,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "20") int size) {
        return catalog.searchMovies(search, page, size);
    }

    @GetMapping("/movies/{id}")
    public MovieResponse movie(@PathVariable Long id) {
        return catalog.getMovie(id);
    }

    @GetMapping("/shows")
    public PageResponse<ShowResponse> shows(
            @RequestParam(required = false) Long movieId,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return catalog.browseShows(movieId, city, date, page, size);
    }
}
