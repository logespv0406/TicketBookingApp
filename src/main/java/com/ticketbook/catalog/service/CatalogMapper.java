// catalog/service/CatalogMapper.java
package com.ticketbook.catalog.service;

import com.ticketbook.catalog.dto.CatalogDtos.*;
import com.ticketbook.catalog.entity.*;

final class CatalogMapper {
    private CatalogMapper() {}

    static CityResponse toResponse(City c) {
        return new CityResponse(c.getId(), c.getName(), c.getState());
    }

    static TheatreResponse toResponse(Theatre t) {
        return new TheatreResponse(t.getId(), t.getName(), t.getAddress(),
                t.getCity().getId(), t.getCity().getName());
    }

    static ScreenResponse toResponse(Screen s) {
        return new ScreenResponse(s.getId(), s.getName(), s.getTheatre().getId(), s.getTotalSeats());
    }

    static MovieResponse toResponse(Movie m) {
        return new MovieResponse(m.getId(), m.getTitle(), m.getDescription(), m.getDurationMinutes(),
                m.getLanguage(), m.getGenre(), m.getReleaseDate(), m.getPosterUrl());
    }

    static ShowResponse toResponse(Show s) {
        Screen screen = s.getScreen();
        Theatre theatre = screen.getTheatre();
        return new ShowResponse(s.getId(), s.getMovie().getId(), s.getMovie().getTitle(),
                screen.getId(), screen.getName(), theatre.getId(), theatre.getName(),
                theatre.getCity().getName(), s.getStartTime(), s.getEndTime(), s.getBasePrice());
    }
}