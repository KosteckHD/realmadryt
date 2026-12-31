package pl.realmadryt.cinema.persistence;

import static org.junit.jupiter.api.Assertions.*;
import static pl.realmadryt.cinema.persistence.SqlStates.*;

import java.util.List;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Migracje na pustej bazie PostgreSQL oraz ograniczenia modelu bazodanowego.
 *
 * <p>Start kontekstu Spring jest już sprawdzeniem zgodności encji ze schematem, bo profil
 * testowy używa {@code spring.jpa.hibernate.ddl-auto=validate}. Poniższe testy sprawdzają
 * reguły, których Hibernate nie weryfikuje: CHECK, UNIQUE, klucze obce, indeksy i typy czasu.
 * Każdy oczekiwany błąd jest rozpoznawany po kodzie SQLSTATE.
 */
@SpringBootTest
@ActiveProfiles("test")
class SchemaMigrationIntegrationTest {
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

    @Autowired
    JdbcTemplate db;

    long user;
    long movie;
    long room;
    long screening;

    @BeforeEach
    void setUp() {
        for (var table : List.of("user_selected_movies", "reservations", "screenings", "movie_categories", "categories", "movies", "rooms", "users")) {
            db.update("delete from " + table);
        }
        user = insertUser("Anna", "Nowak", "anna@example.test", "CUSTOMER");
        movie = insertMovie("Film", 120);
        room = insertRoom("Sala 1", 200);
        screening = insertScreening(movie, room, "2027-01-10 18:00:00+01", "2027-01-10 20:00:00+01");
    }

    // --- Migracja i struktura ---

    @Test
    void flywayAppliesMigrationsOnEmptyDatabase() {
        assertEquals(Boolean.TRUE, db.queryForObject(
                "select success from flyway_schema_history where version = '1'", Boolean.class));
        var tables = db.queryForList(
                "select table_name from information_schema.tables where table_schema = 'public' "
                        + "and table_name <> 'flyway_schema_history' order by table_name", String.class);
        assertEquals(List.of("categories", "movie_categories", "movies", "reservations", "rooms", "screenings",
                "user_selected_movies", "users"), tables);
        assertEquals(Boolean.TRUE, db.queryForObject(
                "select success from flyway_schema_history where version = '2'", Boolean.class));
    }

    @Test
    void selectedMoviesAreUniqueAndRemovedWithTheirOwnerOrMovie() {
        long unused = insertMovie("Inny film", 90);
        var insert = "insert into user_selected_movies(user_id, movie_id) values (?, ?)";
        db.update(insert, user, unused);
        db.update(insert, user, movie);
        assertViolates(UNIQUE, () -> db.update(insert, user, movie));
        assertViolates(FOREIGN_KEY, () -> db.update(insert, user, -1L));
        db.update("delete from movies where id = ?", unused);
        assertEquals(List.of(movie), db.queryForList("select movie_id from user_selected_movies", Long.class));
        db.update("delete from users where id = ?", user);
        assertEquals(0, db.queryForObject("select count(*) from user_selected_movies", Integer.class));
    }

    @Test
    void entityKeysAreBigintAndTimesAreStoredWithTimeZone() {
        var idTypes = db.queryForList(
                "select distinct data_type from information_schema.columns "
                        + "where table_schema = 'public' and column_name = 'id'", String.class);
        assertEquals(List.of("bigint"), idTypes);
        var timeColumns = db.queryForList(
                "select table_name || '.' || column_name from information_schema.columns "
                        + "where table_schema = 'public' and data_type = 'timestamp with time zone' order by 1", String.class);
        assertEquals(List.of("reservations.cancelled_at", "reservations.created_at",
                "screenings.ends_at", "screenings.starts_at", "users.created_at"), timeColumns);
    }

    @Test
    void indexesFromArchitectureDocumentExist() {
        var indexes = db.queryForList("select indexname from pg_indexes where schemaname = 'public'", String.class);
        assertTrue(indexes.containsAll(List.of(
                "categories_name_lower_uidx",
                "movie_categories_category_idx",
                "screenings_movie_idx",
                "screenings_room_starts_idx",
                "reservations_user_screening_status_idx",
                "reservations_screening_status_idx",
                "users_email_key",
                "rooms_name_key")), indexes::toString);
    }

    // --- Użytkownicy ---

    @Test
    void usersRejectBlankNamesUnnormalizedOrDuplicateEmailAndUnknownRole() {
        assertViolates(CHECK, () -> insertUser(" ", "Nowak", "b@example.test", "CUSTOMER"));
        assertViolates(CHECK, () -> insertUser("Anna", "", "b@example.test", "CUSTOMER"));
        assertViolates(CHECK, () -> insertUser("Anna", "Nowak", "Anna.Big@Example.test", "CUSTOMER"));
        assertViolates(CHECK, () -> insertUser("Anna", "Nowak", " b@example.test", "CUSTOMER"));
        assertViolates(UNIQUE, () -> insertUser("Inna", "Osoba", "anna@example.test", "EMPLOYEE"));
        assertViolates(CHECK, () -> insertUser("Anna", "Nowak", "c@example.test", "SUPERUSER"));
        assertViolates(NOT_NULL, () -> db.update(
                "insert into users(first_name, last_name, email, password_hash, role, created_at) "
                        + "values ('Anna', 'Nowak', 'd@example.test', null, 'CUSTOMER', now())"));
    }

    @Test
    void allThreeRolesAreAccepted() {
        insertUser("Ewa", "Klient", "ewa@example.test", "CUSTOMER");
        insertUser("Jan", "Pracownik", "jan@example.test", "EMPLOYEE");
        insertUser("Ola", "Admin", "ola@example.test", "ADMIN");
        assertEquals(4, db.queryForObject("select count(*) from users", Integer.class));
    }

    // --- Filmy i kategorie ---

    @Test
    void moviesRequireTitleAndPositiveDurationButDescriptionIsOptional() {
        assertViolates(CHECK, () -> insertMovie("   ", 90));
        assertViolates(CHECK, () -> insertMovie("Film", 0));
        assertViolates(CHECK, () -> insertMovie("Film", -5));
        assertNull(db.queryForObject("select description from movies where id = ?", String.class, movie));
    }

    @Test
    void categoryNamesAreUniqueIgnoringCase() {
        insertCategory("Dramat");
        assertViolates(UNIQUE, () -> insertCategory("DRAMAT"));
        assertViolates(UNIQUE, () -> insertCategory("dramat"));
        assertViolates(CHECK, () -> insertCategory(" "));
    }

    @Test
    void movieCanHaveManyCategoriesAndCategoryManyMovies() {
        long drama = insertCategory("Dramat");
        long comedy = insertCategory("Komedia");
        long second = insertMovie("Drugi film", 95);
        db.update("insert into movie_categories(movie_id, category_id) values (?, ?), (?, ?), (?, ?)",
                movie, drama, movie, comedy, second, drama);
        assertEquals(2, db.queryForObject("select count(*) from movie_categories where movie_id = ?", Integer.class, movie));
        assertEquals(2, db.queryForObject("select count(*) from movie_categories where category_id = ?", Integer.class, drama));
        assertViolates(UNIQUE, () -> db.update("insert into movie_categories(movie_id, category_id) values (?, ?)", movie, drama));
        assertViolates(FOREIGN_KEY, () -> db.update("insert into movie_categories(movie_id, category_id) values (?, 999999)", movie));
    }

    @Test
    void deletingMovieOrCategoryRemovesOnlyTheLink() {
        long drama = insertCategory("Dramat");
        long comedy = insertCategory("Komedia");
        long unused = insertMovie("Film bez seansów", 95);
        db.update("insert into movie_categories(movie_id, category_id) values (?, ?), (?, ?)", unused, drama, unused, comedy);

        db.update("delete from categories where id = ?", comedy);
        assertEquals(1, db.queryForObject("select count(*) from movie_categories where movie_id = ?", Integer.class, unused));
        assertEquals(1, db.queryForObject("select count(*) from movies where id = ?", Integer.class, unused));

        db.update("delete from movies where id = ?", unused);
        assertEquals(0, db.queryForObject("select count(*) from movie_categories where movie_id = ?", Integer.class, unused));
        assertEquals(1, db.queryForObject("select count(*) from categories where id = ?", Integer.class, drama));
    }

    // --- Sale i seanse ---

    @Test
    void roomsHaveUniqueNamesAndDifferentPositiveCapacities() {
        insertRoom("Sala 2", 30);
        insertRoom("Sala VIP", 12);
        assertEquals(List.of(12, 30, 200), db.queryForList("select capacity from rooms order by capacity", Integer.class));
        assertViolates(CHECK, () -> insertRoom("Pusta", 0));
        assertViolates(CHECK, () -> insertRoom("Ujemna", -1));
        assertViolates(CHECK, () -> insertRoom(" ", 10));
        assertViolates(UNIQUE, () -> insertRoom("Sala 1", 50));
    }

    @Test
    void screeningMustEndAfterItStartsAndReferenceExistingMovieAndRoom() {
        assertViolates(CHECK, () -> insertScreening(movie, room, "2027-01-11 18:00:00+00", "2027-01-11 18:00:00+00"));
        assertViolates(CHECK, () -> insertScreening(movie, room, "2027-01-11 18:00:00+00", "2027-01-11 17:00:00+00"));
        assertViolates(FOREIGN_KEY, () -> insertScreening(999999, room, "2027-01-11 18:00:00+00", "2027-01-11 19:00:00+00"));
        assertViolates(FOREIGN_KEY, () -> insertScreening(movie, 999999, "2027-01-11 18:00:00+00", "2027-01-11 19:00:00+00"));
    }

    @Test
    void screeningTimeIsStoredAsInstantRegardlessOfOffset() {
        assertEquals(Boolean.TRUE, db.queryForObject(
                "select starts_at = timestamptz '2027-01-10 17:00:00+00' from screenings where id = ?", Boolean.class, screening));
    }

    @Test
    void roomOrMovieUsedByScreeningCannotBeDeletedButUnusedRoomCan() {
        assertViolates(FOREIGN_KEY, () -> db.update("delete from movies where id = ?", movie));
        assertViolates(FOREIGN_KEY, () -> db.update("delete from rooms where id = ?", room));
        long unusedRoom = insertRoom("Sala 3", 40);
        assertEquals(1, db.update("delete from rooms where id = ?", unusedRoom));
    }

    // --- Rezerwacje ---

    @Test
    void reservationRequiresPositiveTicketsAndKnownStatus() {
        insertReservation(user, screening, 2, "CONFIRMED", null);
        assertViolates(CHECK, () -> insertReservation(user, screening, 0, "CONFIRMED", null));
        assertViolates(CHECK, () -> insertReservation(user, screening, -1, "CONFIRMED", null));
        assertViolates(CHECK, () -> insertReservation(user, screening, 1, "PENDING", null));
        assertViolates(FOREIGN_KEY, () -> insertReservation(999999, screening, 1, "CONFIRMED", null));
        assertViolates(FOREIGN_KEY, () -> insertReservation(user, 999999, 1, "CONFIRMED", null));
    }

    @Test
    void cancellationTimeMustMatchReservationStatus() {
        insertReservation(user, screening, 1, "CANCELLED", "2026-12-03 10:00:00+00");
        assertViolates(CHECK, () -> insertReservation(user, screening, 1, "CONFIRMED", "2026-12-03 10:00:00+00"));
        assertViolates(CHECK, () -> insertReservation(user, screening, 1, "CANCELLED", null));
    }

    @Test
    void screeningAndUserWithReservationHistoryCannotBeDeleted() {
        insertReservation(user, screening, 1, "CANCELLED", "2026-12-03 10:00:00+00");
        assertViolates(FOREIGN_KEY, () -> db.update("delete from screenings where id = ?", screening));
        assertViolates(FOREIGN_KEY, () -> db.update("delete from users where id = ?", user));
    }

    // --- Pomocnicze zapisy przez SQL, z pominięciem klas domenowych ---

    long insertUser(String firstName, String lastName, String email, String role) {
        return db.queryForObject("insert into users(first_name, last_name, email, password_hash, role, created_at) "
                + "values (?, ?, ?, 'hash', ?, now()) returning id", Long.class, firstName, lastName, email, role);
    }

    long insertMovie(String title, int durationMinutes) {
        return db.queryForObject("insert into movies(title, duration_minutes) values (?, ?) returning id",
                Long.class, title, durationMinutes);
    }

    long insertCategory(String name) {
        return db.queryForObject("insert into categories(name) values (?) returning id", Long.class, name);
    }

    long insertRoom(String name, int capacity) {
        return db.queryForObject("insert into rooms(name, capacity) values (?, ?) returning id", Long.class, name, capacity);
    }

    long insertScreening(long movieId, long roomId, String startsAt, String endsAt) {
        return db.queryForObject("insert into screenings(movie_id, room_id, starts_at, ends_at) "
                + "values (?, ?, cast(? as timestamptz), cast(? as timestamptz)) returning id",
                Long.class, movieId, roomId, startsAt, endsAt);
    }

    long insertReservation(long userId, long screeningId, int tickets, String status, String cancelledAt) {
        var sql = "insert into reservations(user_id, screening_id, ticket_count, status, created_at, cancelled_at) values (?, ?, ?, ?, now(), ";
        if (cancelledAt == null) {
            return db.queryForObject(sql + "null) returning id", Long.class, userId, screeningId, tickets, status);
        }
        return db.queryForObject(sql + "cast(? as timestamptz)) returning id",
                Long.class, userId, screeningId, tickets, status, cancelledAt);
    }
}
