package pl.realmadryt.cinema.movie;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import pl.realmadryt.cinema.common.ApiException;
import pl.realmadryt.cinema.movie.api.dto.MovieResponse;
import pl.realmadryt.cinema.user.UserRepository;

@Service
@PreAuthorize("hasRole('CUSTOMER')")
public class SelectedMovieService {
    private static final int LIMIT = 20;
    private final UserRepository users;
    private final MovieRepository movies;
    private final SelectedMovieRepository selections;

    public SelectedMovieService(UserRepository users, MovieRepository movies, SelectedMovieRepository selections) {
        this.users = users;
        this.movies = movies;
        this.selections = selections;
    }

    @Transactional(readOnly = true)
    public List<MovieResponse> listOwn(Long userId) {
        var ids = selections.findMovieIdsByUserId(userId);
        if (ids.isEmpty()) {
            return List.of();
        }
        return movies.findWithCategoriesByIds(ids).stream().map(MovieResponse::from).toList();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void select(Long userId, Long movieId) {
        lockUser(userId);
        if (!movies.existsById(movieId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Nie znaleziono filmu.");
        }
        var selection = new SelectedMovie(userId, movieId);
        if (selections.existsById(selection.getId())) {
            return;
        }
        if (selections.countByIdUserId(userId) >= LIMIT) {
            throw new ApiException(HttpStatus.CONFLICT, "Lista może zawierać najwyżej 20 filmów.");
        }
        selections.saveAndFlush(selection);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void remove(Long userId, Long movieId) {
        lockUser(userId);
        selections.deleteByIdUserIdAndIdMovieId(userId, movieId);
    }

    private void lockUser(Long userId) {
        users.findLockedById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Nie znaleziono użytkownika."));
    }
}
