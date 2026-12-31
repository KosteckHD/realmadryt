package pl.realmadryt.cinema.screening;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface ScreeningRepository extends JpaRepository<Screening, Long> {
 @Lock(LockModeType.PESSIMISTIC_WRITE)
 @Query("select s from Screening s where s.id = :id")
 Optional<Screening> findLockedById(@Param("id") Long id);
}
