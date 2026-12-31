package pl.realmadryt.cinema.reservation;
import java.util.Optional;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface ReservationRepository extends JpaRepository<Reservation, Long> {
 Optional<Reservation> findByIdAndUserId(Long id, Long userId);
 Page<Reservation> findByUserId(Long userId, Pageable pageable);
 @Query("select coalesce(sum(r.ticketCount),0) from Reservation r where r.screening.id = :screeningId and r.status = pl.realmadryt.cinema.reservation.ReservationStatus.CONFIRMED")
 long confirmedTickets(@Param("screeningId") Long screeningId);
 @Query("select coalesce(sum(r.ticketCount),0) from Reservation r where r.screening.id = :screeningId and r.user.id = :userId and r.status = pl.realmadryt.cinema.reservation.ReservationStatus.CONFIRMED")
 long confirmedTicketsForUser(@Param("screeningId") Long screeningId,@Param("userId") Long userId);
}
