package pl.realmadryt.cinema.persistence;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import org.junit.jupiter.api.Test;
import pl.realmadryt.cinema.movie.Category;
import pl.realmadryt.cinema.movie.Movie;
import pl.realmadryt.cinema.room.Room;
import pl.realmadryt.cinema.screening.Screening;
import pl.realmadryt.cinema.user.Role;
import pl.realmadryt.cinema.user.User;

/**
 * M1-06: reguły pilnowane przez same klasy modelu, zanim dane trafią do bazy.
 * Odpowiadają ograniczeniom CHECK z migracji V1. Test nie wymaga Dockera.
 * Reguły klasy {@code Reservation} sprawdza istniejący {@code ReservationTest}.
 */
class DomainModelInvariantsTest {
    static final Instant START = Instant.parse("2027-01-10T17:00:00Z");

    @Test
    void roomCapacityMustBePositive() {
        assertThrows(IllegalArgumentException.class, () -> new Room("Sala", 0));
        assertThrows(IllegalArgumentException.class, () -> new Room("Sala", -10));
        var small = new Room("Sala kameralna", 12);
        var large = new Room("Sala główna", 250);
        assertEquals(12, small.getCapacity());
        assertEquals(250, large.getCapacity());
        assertEquals("Sala główna", large.getName());
    }

    @Test
    void movieDurationMustBePositive() {
        assertThrows(IllegalArgumentException.class, () -> new Movie("Film", null, 0));
        assertThrows(IllegalArgumentException.class, () -> new Movie("Film", null, -1));
        assertEquals(90, new Movie("Film", null, 90).getDurationMinutes());
    }

    @Test
    void assigningCategoriesReplacesPreviousSetAndExposesReadOnlyCopy() {
        var drama = new Category("Dramat");
        var comedy = new Category("Komedia");
        var movie = new Movie("Film", "Opis", 100);
        movie.assignCategories(Set.of(drama, comedy));
        assertEquals(Set.of(drama, comedy), movie.getCategories());

        movie.assignCategories(Set.of(comedy));
        assertEquals(Set.of(comedy), movie.getCategories());
        assertThrows(UnsupportedOperationException.class, () -> movie.getCategories().add(drama));
        assertEquals(1, movie.getCategories().size());
    }

    @Test
    void screeningMustEndAfterItStarts() {
        var movie = new Movie("Film", null, 120);
        var room = new Room("Sala", 100);
        assertThrows(IllegalArgumentException.class, () -> new Screening(movie, room, START, START));
        assertThrows(IllegalArgumentException.class, () -> new Screening(movie, room, START, START.minusSeconds(60)));
        var screening = new Screening(movie, room, START, START.plus(Duration.ofMinutes(120)));
        assertSame(movie, screening.getMovie());
        assertSame(room, screening.getRoom());
        assertEquals(Duration.ofMinutes(120), Duration.between(screening.getStartsAt(), screening.getEndsAt()));
    }

    @Test
    void changingContactDetailsKeepsRoleAndPassword() {
        var user = new User("Jan", "Kowalski", "jan@example.test", "{bcrypt}hash", Role.EMPLOYEE);
        user.changeContactDetails("Janusz", "Nowak", "janusz@example.test");
        assertEquals("Janusz", user.getFirstName());
        assertEquals("Nowak", user.getLastName());
        assertEquals("janusz@example.test", user.getEmail());
        assertEquals(Role.EMPLOYEE, user.getRole());
        assertEquals("{bcrypt}hash", user.getPasswordHash());
        assertNotNull(user.getCreatedAt());
    }
}
