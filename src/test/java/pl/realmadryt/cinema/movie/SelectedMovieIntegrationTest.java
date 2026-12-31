package pl.realmadryt.cinema.movie;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.*;
import org.testcontainers.postgresql.PostgreSQLContainer;
import pl.realmadryt.cinema.common.ApiException;

@SpringBootTest
@ActiveProfiles("test")
@WithMockUser(roles = "CUSTOMER")
class SelectedMovieIntegrationTest {
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17.7");
    static { POSTGRES.start(); }

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @AfterAll
    static void stop() { POSTGRES.stop(); }

    @Autowired JdbcTemplate db;
    @Autowired SelectedMovieService service;
    long customer;
    long other;
    java.util.List<Long> ids;

    @BeforeEach
    void prepare() {
        db.update("delete from reservations");
        db.update("delete from screenings");
        db.update("delete from movies");
        db.update("delete from users");
        var insert = """
                insert into users(first_name,last_name,email,password_hash,role,created_at)
                values ('Anna','Nowak',?,'hash','CUSTOMER',now()) returning id
                """;
        customer = db.queryForObject(insert, Long.class, "one@example.test");
        other = db.queryForObject(insert, Long.class, "two@example.test");
        ids = db.queryForList("""
                insert into movies(title,duration_minutes)
                select 'Film ' || n, 90 from generate_series(1,21) n returning id
                """, Long.class);
        ids.subList(0, 19).forEach(id -> service.select(customer, id));
    }

    @Test
    void limitAppliesPerAccountAndOnlyToNewSelections() {
        service.select(customer, ids.get(19));
        service.select(customer, ids.getFirst());
        var error = assertThrows(ApiException.class, () -> service.select(customer, ids.getLast()));
        assertEquals(HttpStatus.CONFLICT, error.status());
        service.select(other, ids.getFirst());
        assertEquals(1, service.listOwn(other).size());
        service.remove(customer, ids.getFirst());
        service.select(customer, ids.getLast());
        assertEquals(20, service.listOwn(customer).size());
        assertEquals(1, service.listOwn(other).size());
    }

    @Test
    void concurrentRequestsCompeteForTheLastSlot() throws Exception {
        var start = new CyclicBarrier(2);
        var executor = Executors.newFixedThreadPool(2);
        var pool = new org.springframework.security.concurrent.DelegatingSecurityContextExecutorService(executor);
        try (executor) {
            var results = ids.subList(19, 21).stream().map(id -> pool.submit(() -> {
                start.await(5, TimeUnit.SECONDS);
                try {
                    service.select(customer, id);
                    return 204;
                } catch (ApiException error) {
                    return error.status().value();
                }
            })).toList();
            int first = results.getFirst().get(15, TimeUnit.SECONDS);
            int second = results.getLast().get(15, TimeUnit.SECONDS);
            assertEquals(java.util.Set.of(204, 409), java.util.Set.of(first, second));
        }
        assertEquals(20, service.listOwn(customer).size());
    }
}
