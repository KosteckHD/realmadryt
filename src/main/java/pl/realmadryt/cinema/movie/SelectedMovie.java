package pl.realmadryt.cinema.movie;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "user_selected_movies")
public class SelectedMovie {
    @EmbeddedId
    private SelectedMovieId id;

    protected SelectedMovie() {}

    public SelectedMovie(Long userId, Long movieId) {
        id = new SelectedMovieId(userId, movieId);
    }

    public SelectedMovieId getId() {
        return id;
    }
}
