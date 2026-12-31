package pl.realmadryt.cinema.reservation;
import java.time.Instant;
public record ReservationView(Long id, Long screeningId, int ticketCount, ReservationStatus status, Instant createdAt, Instant cancelledAt) {
 static ReservationView from(Reservation r){return new ReservationView(r.getId(),r.getScreening().getId(),r.getTicketCount(),r.getStatus(),r.getCreatedAt(),r.getCancelledAt());}
}
