package pl.realmadryt.cinema.movie;

import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;
import pl.realmadryt.cinema.movie.api.dto.MovieFilter;

final class MovieSpecifications {
    private MovieSpecifications() {}

    static Specification<Movie> matching(MovieFilter filter) {
        return (root, query, builder) -> {
            var conditions = new ArrayList<Predicate>();
            if (filter.title() != null && !filter.title().isBlank()) {
                String title = filter.title().strip().toLowerCase(Locale.ROOT)
                        .replace("!", "!!").replace("%", "!%").replace("_", "!_");
                conditions.add(builder.like(builder.lower(root.get("title")), "%" + title + "%", '!'));
            }
            if (filter.categoryId() != null) {
                conditions.add(builder.equal(root.join("categories").get("id"), filter.categoryId()));
            }
            if (filter.minDuration() != null) {
                conditions.add(builder.ge(root.get("durationMinutes"), filter.minDuration()));
            }
            if (filter.maxDuration() != null) {
                conditions.add(builder.le(root.get("durationMinutes"), filter.maxDuration()));
            }
            return builder.and(conditions.toArray(Predicate[]::new));
        };
    }
}
