package pl.realmadryt.cinema.persistence;

import static org.junit.jupiter.api.Assertions.*;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.postgresql.PostgreSQLContainer;
import pl.realmadryt.cinema.movie.Category;
import pl.realmadryt.cinema.movie.Movie;
import pl.realmadryt.cinema.reservation.Reservation;
import pl.realmadryt.cinema.reservation.ReservationStatus;
import pl.realmadryt.cinema.room.Room;
import pl.realmadryt.cinema.screening.Screening;
import pl.realmadryt.cinema.user.Role;
import pl.realmadryt.cinema.user.User;

/**
 * M1-06: zapis i odczyt encji przez JPA na PostgreSQL.
 *
 * <p>Każdy test zapisuje dane w jednej transakcji, a odczytuje je w kolejnej. Dzięki temu
 * wartości pochodzą z bazy, a nie z kontekstu trwałości. Wynik zapisu sprawdzany jest
 * dodatkowo zwykłym SQL, aby potwierdzić faktyczną postać danych w tabelach.
 */
@SpringBootTest
@ActiveProfiles("test")
class JpaMappingIntegrationTest {
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17.7");

    static {
        POSTGRES.start();
    }

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @AfterAll
    static void stop() {
        POSTGRES.stop();
    }

    static final Instant STARTS_AT = Instant.parse("2027-01-10T17:00:00Z");

    @Autowired
    JdbcTemplate db;

    @Autowired
    EntityManager entityManager;

    @Autowired
    TransactionTemplate transactions;

    @BeforeEach
    void cleanDatabase() {
        for (var table : List.of("reservations", "screenings", "movie_categories", "categories", "movies", "rooms", "users")) {
            db.update("delete from " + table);
        }
    }

    @Test
    void userWithRoleIsStoredAsTextAndReadBack() {
        long id = persist(new User("Jan", "Kowalski", "jan@example.test", "{bcrypt}hash", Role.EMPLOYEE));

        assertEquals("EMPLOYEE", db.queryForObject("select role from users where id = ?", String.class, id));
        transactions.executeWithoutResult(status -> {
            var loaded = entityManager.find(User.class, id);
            assertEquals(Role.EMPLOYEE, loaded.getRole());
            assertEquals("jan@example.test", loaded.getEmail());
            assertEquals("Kowalski", loaded.getLastName());
            assertNotNull(loaded.getCreatedAt());
        });
    }

    @Test
    void screeningReferencesMovieAndRoomLazilyAndKeepsExactInstants() {
        long movieId = persist(new Movie("Diuna", "Opis", 155));
        long roomId = persist(new Room("Sala 1", 120));
        long screeningId = transactions.execute(status -> {
            var screening = new Screening(entityManager.find(Movie.class, movieId), entityManager.find(Room.class, roomId),
                    STARTS_AT, STARTS_AT.plus(Duration.ofMinutes(155)));
            entityManager.persist(screening);
            return screening.getId();
        });

        transactions.executeWithoutResult(status -> {
            var loaded = entityManager.find(Screening.class, screeningId);
            assertFalse(Hibernate.isInitialized(loaded.getMovie()), "film seansu powinien być ładowany leniwie");
            assertFalse(Hibernate.isInitialized(loaded.getRoom()), "sala seansu powinna być ładowana leniwie");
            assertEquals(STARTS_AT, loaded.getStartsAt());
            assertEquals(STARTS_AT.plus(Duration.ofMinutes(155)), loaded.getEndsAt());
            assertEquals("Diuna", loaded.getMovie().getTitle());
            assertEquals(120, loaded.getRoom().getCapacity());
        });
        assertEquals(Boolean.TRUE, db.queryForObject(
                "select starts_at = timestamptz '2027-01-10 18:00:00+01' from screenings where id = ?", Boolean.class, screeningId));
    }

    @Test
    void reservationCancellationIsPersistedWithMicrosecondPrecision() {
        long userId = persist(new User("Anna", "Nowak", "anna@example.test", "{bcrypt}hash", Role.CUSTOMER));
        long screeningId = persistScreening("Sala 1", 50);
        var created = transactions.execute(status -> {
            var reservation = new Reservation(entityManager.find(User.class, userId), entityManager.find(Screening.class, screeningId), 3);
            entityManager.persist(reservation);
            return reservation;
        });
        assertEquals("CONFIRMED", db.queryForObject("select status from reservations where id = ?", String.class, created.getId()));
        assertEquals(Boolean.TRUE, db.queryForObject("select cancelled_at is null from reservations where id = ?", Boolean.class, created.getId()));

        var cancelledAt = Instant.parse("2026-12-03T10:15:30.123456789Z");
        transactions.executeWithoutResult(status -> entityManager.find(Reservation.class, created.getId()).cancel(cancelledAt));

        assertEquals("CANCELLED", db.queryForObject("select status from reservations where id = ?", String.class, created.getId()));
        transactions.executeWithoutResult(status -> {
            var loaded = entityManager.find(Reservation.class, created.getId());
            assertEquals(ReservationStatus.CANCELLED, loaded.getStatus());
            assertEquals(Instant.parse("2026-12-03T10:15:30.123456Z"), loaded.getCancelledAt());
            assertEquals(created.getCreatedAt(), loaded.getCreatedAt());
            assertEquals(3, loaded.getTicketCount());
            assertEquals(userId, loaded.getUser().getId());
            assertEquals(screeningId, loaded.getScreening().getId());
        });
    }

    @Test
    void changingMovieCategoriesUpdatesOnlyJoinTable() {
        long dramaId = persist(new Category("Dramat"));
        long comedyId = persist(new Category("Komedia"));
        long movieId = transactions.execute(status -> {
            var movie = new Movie("Film", null, 100);
            movie.assignCategories(Set.of(entityManager.find(Category.class, dramaId), entityManager.find(Category.class, comedyId)));
            entityManager.persist(movie);
            return movie.getId();
        });
        assertEquals(2, db.queryForObject("select count(*) from movie_categories where movie_id = ?", Integer.class, movieId));

        transactions.executeWithoutResult(status -> entityManager.find(Movie.class, movieId)
                .assignCategories(Set.of(entityManager.find(Category.class, dramaId))));

        assertEquals(List.of(dramaId), db.queryForList(
                "select category_id from movie_categories where movie_id = ?", Long.class, movieId));
        assertEquals(2, db.queryForObject("select count(*) from categories", Integer.class));
    }

    @Test
    void oneCategoryCanBeSharedByManyMoviesAndQueriedWithoutDuplicates() {
        long dramaId = persist(new Category("Dramat"));
        long comedyId = persist(new Category("Komedia"));
        transactions.executeWithoutResult(status -> {
            var drama = entityManager.find(Category.class, dramaId);
            var comedy = entityManager.find(Category.class, comedyId);
            var first = new Movie("Pierwszy", null, 90);
            first.assignCategories(Set.of(drama, comedy));
            var second = new Movie("Drugi", null, 95);
            second.assignCategories(Set.of(drama));
            entityManager.persist(first);
            entityManager.persist(second);
        });

        transactions.executeWithoutResult(status -> {
            var titles = entityManager.createQuery(
                    "select distinct m.title from Movie m join m.categories c where c.id in :ids order by m.title", String.class)
                    .setParameter("ids", List.of(dramaId, comedyId))
                    .getResultList();
            assertEquals(List.of("Drugi", "Pierwszy"), titles);
        });
    }

    @Test
    void roomUsedByScreeningCannotBeRemovedThroughJpa() {
        long screeningId = persistScreening("Sala 2", 40);
        long roomId = db.queryForObject("select room_id from screenings where id = ?", Long.class, screeningId);

        assertThrows(PersistenceException.class, () -> transactions.executeWithoutResult(status -> {
            entityManager.remove(entityManager.find(Room.class, roomId));
            entityManager.flush();
        }));
        assertEquals(1, db.queryForObject("select count(*) from rooms where id = ?", Integer.class, roomId));
    }

    private long persist(Object entity) {
        return transactions.execute(status -> {
            entityManager.persist(entity);
            entityManager.flush();
            return (Long) entityManager.getEntityManagerFactory().getPersistenceUnitUtil().getIdentifier(entity);
        });
    }

    private long persistScreening(String roomName, int capacity) {
        return transactions.execute(status -> {
            var movie = new Movie("Film", null, 120);
            var room = new Room(roomName, capacity);
            entityManager.persist(movie);
            entityManager.persist(room);
            var screening = new Screening(movie, room, STARTS_AT, STARTS_AT.plus(Duration.ofMinutes(120)));
            entityManager.persist(screening);
            entityManager.flush();
            return screening.getId();
        });
    }
}
