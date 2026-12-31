package pl.realmadryt.cinema.movie;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface SelectedMovieRepository extends JpaRepository<SelectedMovie, SelectedMovieId> {
    long countByIdUserId(Long userId);

    @Query("select s.id.movieId from SelectedMovie s where s.id.userId = :userId")
    List<Long> findMovieIdsByUserId(Long userId);

    void deleteByIdUserIdAndIdMovieId(Long userId, Long movieId);
}
