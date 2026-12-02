// catalog/dto/CatalogDtos.java
package com.ticketbook.catalog.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public final class CatalogDtos {
    private CatalogDtos() {}

    public record CityRequest(
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Size(max = 100) String state) {}

    public record CityResponse(Long id, String name, String state) {}

    public record TheatreRequest(
            @NotNull Long cityId,
            @NotBlank @Size(max = 150) String name,
            @NotBlank @Size(max = 300) String address) {}

    public record TheatreResponse(Long id, String name, String address, Long cityId, String cityName) {}

    public record ScreenRequest(
            @NotBlank @Size(max = 50) String name,
            @Min(1) @Max(26) int rows,
            @Min(1) @Max(50) int seatsPerRow) {}

    public record ScreenResponse(Long id, String name, Long theatreId, int totalSeats) {}

    public record MovieRequest(
            @NotBlank @Size(max = 200) String title,
            @Size(max = 2000) String description,
            @Min(1) @Max(600) int durationMinutes,
            @NotBlank @Size(max = 50) String language,
            @Size(max = 100) String genre,
            LocalDate releaseDate,
            @Size(max = 500) String posterUrl) {}

    public record MovieResponse(Long id, String title, String description, int durationMinutes,
                                String language, String genre, LocalDate releaseDate, String posterUrl) {}

    public record ShowRequest(
            @NotNull Long movieId,
            @NotNull Long screenId,
            @NotNull Instant startTime,
            @NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal basePrice) {}

    public record ShowResponse(Long id, Long movieId, String movieTitle,
                               Long screenId, String screenName,
                               Long theatreId, String theatreName, String city,
                               Instant startTime, Instant endTime, BigDecimal basePrice) {}
}