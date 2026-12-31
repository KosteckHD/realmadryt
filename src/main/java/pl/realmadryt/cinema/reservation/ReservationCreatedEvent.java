package pl.realmadryt.cinema.reservation;
public record ReservationCreatedEvent(Long reservationId, Long screeningId, String email, int ticketCount) {}
