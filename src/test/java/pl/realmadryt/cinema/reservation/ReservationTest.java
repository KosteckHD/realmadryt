package pl.realmadryt.cinema.reservation;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class ReservationTest {
    @Test
    void ticketCountMustBePositive() {
        assertThrows(IllegalArgumentException.class, () -> new Reservation(null, null, 0));
        assertThrows(IllegalArgumentException.class, () -> new Reservation(null, null, -1));
    }

    @Test
    void cancellationIsIdempotentAndRetainsFirstCancellationTime() {
        var reservation = new Reservation(null, null, 2);
        var first = Instant.parse("2026-12-03T10:00:00Z");
        reservation.cancel(first);
        reservation.cancel(first.plusSeconds(60));
        assertEquals(ReservationStatus.CANCELLED, reservation.getStatus());
        assertEquals(first, reservation.getCancelledAt());
    }
}
