// catalog/controller/AdminCatalogController.java
package com.ticketbook.catalog.controller;

import com.ticketbook.catalog.dto.CatalogDtos.*;
import com.ticketbook.catalog.service.CatalogAdminService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")   // protected by SecurityConfig: ADMIN / SUPER_ADMIN only
public class AdminCatalogController {

    private final CatalogAdminService admin;

    public AdminCatalogController(CatalogAdminService admin) {
        this.admin = admin;
    }

    @PostMapping("/cities")
    @ResponseStatus(HttpStatus.CREATED)
    public CityResponse createCity(@Valid @RequestBody CityRequest req) {
        return admin.createCity(req);
    }

    @PostMapping("/theatres")
    @ResponseStatus(HttpStatus.CREATED)
    public TheatreResponse createTheatre(@Valid @RequestBody TheatreRequest req) {
        return admin.createTheatre(req);
    }

    @PostMapping("/theatres/{theatreId}/screens")
    @ResponseStatus(HttpStatus.CREATED)
    public ScreenResponse createScreen(@PathVariable Long theatreId, @Valid @RequestBody ScreenRequest req) {
        return admin.createScreen(theatreId, req);
    }

    @PostMapping("/movies")
    @ResponseStatus(HttpStatus.CREATED)
    public MovieResponse createMovie(@Valid @RequestBody MovieRequest req) {
        return admin.createMovie(req);
    }

    @PutMapping("/movies/{id}")
    public MovieResponse updateMovie(@PathVariable Long id, @Valid @RequestBody MovieRequest req) {
        return admin.updateMovie(id, req);
    }

    @PostMapping("/shows")
    @ResponseStatus(HttpStatus.CREATED)
    public ShowResponse createShow(@Valid @RequestBody ShowRequest req) {
        return admin.createShow(req);
    }
}