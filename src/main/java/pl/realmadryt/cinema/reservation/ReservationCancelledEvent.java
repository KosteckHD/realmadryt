package pl.realmadryt.cinema.reservation;
public record ReservationCancelledEvent(Long reservationId, Long screeningId, String email, int ticketCount) {}
