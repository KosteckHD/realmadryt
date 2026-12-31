package pl.realmadryt.cinema.movie;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;

@Embeddable
public record SelectedMovieId(
        @Column(name = "user_id") Long userId,
        @Column(name = "movie_id") Long movieId
) implements Serializable {}
