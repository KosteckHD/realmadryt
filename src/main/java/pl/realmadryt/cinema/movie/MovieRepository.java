package pl.realmadryt.cinema.movie;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface MovieRepository extends JpaRepository<Movie, Long>, JpaSpecificationExecutor<Movie> {
    @Query("""
            select distinct m from Movie m left join fetch m.categories
            where m.id in :ids order by m.title, m.id
            """)
    List<Movie> findWithCategoriesByIds(Collection<Long> ids);
}
