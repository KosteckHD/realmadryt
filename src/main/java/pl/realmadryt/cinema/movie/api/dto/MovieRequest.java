package pl.realmadryt.cinema.movie.api.dto;

import jakarta.validation.constraints.*;
import java.util.Set;

public record MovieRequest(
        @NotBlank String title,
        String description,
        @NotNull @Positive Integer durationMinutes,
        @NotNull Set<@NotNull @Positive Long> categoryIds
) {}
