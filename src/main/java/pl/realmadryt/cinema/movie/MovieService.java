package pl.realmadryt.cinema.movie;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.realmadryt.cinema.common.ApiException;
import pl.realmadryt.cinema.movie.api.dto.*;

@Service
@Transactional(readOnly = true)
public class MovieService {
    private final MovieRepository movies;
    private final CategoryRepository categories;

    public MovieService(MovieRepository movies, CategoryRepository categories) {
        this.movies = movies;
        this.categories = categories;
    }

    @Transactional
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'ADMIN')")
    public MovieResponse create(MovieRequest request) {
        var movie = new Movie(request.title(), request.description(), request.durationMinutes());
        movie.assignCategories(resolveCategories(request.categoryIds()));
        return MovieResponse.from(movies.saveAndFlush(movie));
    }

    public MovieResponse find(Long id) {
        return MovieResponse.from(getRequired(id));
    }

    public Page<MovieResponse> list(MovieFilter filter, Pageable page) {
        if (filter.minDuration() != null && filter.maxDuration() != null
                && filter.minDuration() > filter.maxDuration()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Minimalny czas przekracza maksymalny.");
        }
        var result = movies.findAll(MovieSpecifications.matching(filter), page);
        if (result.isEmpty()) {
            return result.map(MovieResponse::from);
        }
        var ids = result.map(Movie::getId).getContent();
        var byId = movies.findWithCategoriesByIds(ids).stream()
                .collect(Collectors.toMap(Movie::getId, MovieResponse::from));
        return result.map(movie -> byId.get(movie.getId()));
    }

    @Transactional
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'ADMIN')")
    public MovieResponse update(Long id, MovieRequest request) {
        var movie = getRequired(id);
        var selected = resolveCategories(request.categoryIds());
        movie.updateDetails(request.title(), request.description(), request.durationMinutes());
        movie.assignCategories(selected);
        movies.flush();
        return MovieResponse.from(movie);
    }

    @Transactional
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'ADMIN')")
    public void delete(Long id) {
        movies.delete(getRequired(id));
        movies.flush();
    }

    private Movie getRequired(Long id) {
        return movies.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Nie znaleziono filmu."));
    }

    private Set<Category> resolveCategories(Set<Long> ids) {
        var found = new HashSet<>(categories.findAllById(ids));
        if (found.size() != ids.size()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Nie znaleziono kategorii.");
        }
        return found;
    }
}
