package pl.realmadryt.cinema.movie.api.dto;

import jakarta.validation.constraints.Positive;

public record MovieFilter(
        String title,
        @Positive Long categoryId,
        @Positive Integer minDuration,
        @Positive Integer maxDuration
) {}
