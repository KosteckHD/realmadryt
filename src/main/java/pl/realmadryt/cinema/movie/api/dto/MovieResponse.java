package pl.realmadryt.cinema.movie.api.dto;

import java.util.Comparator;
import java.util.List;
import pl.realmadryt.cinema.movie.Movie;

public record MovieResponse(
        Long id, String title, String description, int durationMinutes, List<CategoryResponse> categories
) {
    public static MovieResponse from(Movie movie) {
        var categories = movie.getCategories().stream()
                .map(CategoryResponse::from)
                .sorted(Comparator.comparing(CategoryResponse::name).thenComparing(CategoryResponse::id))
                .toList();
        return new MovieResponse(movie.getId(), movie.getTitle(), movie.getDescription(),
                movie.getDurationMinutes(), categories);
    }
}
