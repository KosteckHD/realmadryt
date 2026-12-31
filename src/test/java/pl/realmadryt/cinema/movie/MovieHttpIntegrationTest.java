package pl.realmadryt.cinema.movie;

import static org.junit.jupiter.api.Assertions.*;

import java.net.*;
import java.net.http.*;
import java.time.Duration;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.*;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class MovieHttpIntegrationTest {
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

    @LocalServerPort int port;
    @Autowired JdbcTemplate db;
    @Autowired PasswordEncoder passwords;
    final ObjectMapper json = new ObjectMapper();
    final HttpClient client = HttpClient.newBuilder()
            .cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL)).build();
    String token;

    @BeforeEach
    void prepare() {
        for (String table : new String[]{"reservations", "screenings", "movies", "categories", "rooms", "users"}) {
            db.update("delete from " + table);
        }
        for (String role : new String[]{"EMPLOYEE", "CUSTOMER", "ADMIN"}) {
            db.update("""
                    insert into users(first_name, last_name, email, password_hash, role, created_at)
                    values ('Anna', 'Nowak', ?, ?, ?, now())
                    """, role.toLowerCase(java.util.Locale.ROOT) + "@example.test", passwords.encode("secure-password"), role);
        }
    }

    void login(String account) throws Exception {
        token = send("GET", "/api/auth/csrf", null, 200).get("token").asString();
        send("POST", "/api/auth/login", "email=" + account + "%40example.test&password=secure-password", 204);
        token = send("GET", "/api/auth/csrf", null, 200).get("token").asString();
    }

    JsonNode send(String method, String path, String body, int expected) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .timeout(Duration.ofSeconds(15));
        if (token != null) request.header("X-CSRF-TOKEN", token);
        if (body != null) {
            request.header("Content-Type", path.endsWith("/login") ? "application/x-www-form-urlencoded" : "application/json");
        }
        var response = client.send(request.method(method, body == null
                ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body)).build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(expected, response.statusCode(), response.body());
        return response.body().isEmpty() ? null : json.readTree(response.body());
    }

    @Test
    void catalogCrudSearchAndConflicts() throws Exception {
        send("GET", "/api/movies", null, 200);
        send("GET", "/api/categories", null, 200);
        send("POST", "/api/movies", "{}", 403);
        login("employee");
        long drama = send("POST", "/api/categories", """
                {"name":"Dramat"}
                """, 201).get("id").asLong();
        long comedy = send("POST", "/api/categories", """
                {"name":"Komedia"}
                """, 201).get("id").asLong();
        send("POST", "/api/categories", """
                {"name":" dramat "}
                """, 409);
        send("PUT", "/api/categories/" + comedy, """
                {"name":"Przygoda"}
                """, 200);
        send("GET", "/api/categories/" + comedy, null, 200);
        String film = """
                {"title":"Nocny pociąg","durationMinutes":120,"categoryIds":[%d,%d]}
                """.formatted(drama, comedy);
        long id = send("POST", "/api/movies", film, 201).get("id").asLong();
        long other = send("POST", "/api/movies", film, 201).get("id").asLong();
        var page = send("GET", "/api/movies?title=NOCNY&categoryId=" + drama
                + "&minDuration=120&maxDuration=120&size=1", null, 200);
        assertEquals(2, page.get("totalElements").asLong());
        assertEquals(2, page.get("content").get(0).get("categories").size());
        assertEquals(id, page.get("content").get(0).get("id").asLong());
        send("DELETE", "/api/categories/" + comedy, null, 204);
        assertEquals(1, send("GET", "/api/movies/" + id, null, 200).get("categories").size());
        send("PUT", "/api/movies/" + id, """
                {"title":"Nowy","durationMinutes":90,"categoryIds":[]}
                """, 200);
        send("DELETE", "/api/movies/" + other, null, 204);
        send("GET", "/api/movies/" + other, null, 404);
        db.update("insert into rooms(name,capacity) values ('Sala',100)");
        db.update("""
                insert into screenings(movie_id, room_id, starts_at, ends_at)
                select ?, id, now(), now() + interval '90 minutes' from rooms
                """, id);
        send("DELETE", "/api/movies/" + id, null, 409);
        send("GET", "/api/movies?minDuration=90&maxDuration=30", null, 400);
        send("GET", "/api/movies?size=101", null, 400);
        send("POST", "/api/movies", """
                {"title":"Film","durationMinutes":0,"categoryIds":[]}
                """, 400);
        send("GET", "/api/users/me/selected-movies", null, 403);
        send("POST", "/api/auth/logout", null, 204);
        login("customer");
        send("POST", "/api/movies", film, 403);
        send("DELETE", "/api/categories/" + drama, null, 403);
    }

    @Test
    void listPersistsAcrossLoginsAndRequiresCustomerSession() throws Exception {
        String list = "/api/users/me/selected-movies";
        send("GET", list, null, 401);
        login("admin");
        long id = send("POST", "/api/movies", """
                {"title":"Film","durationMinutes":120,"categoryIds":[]}
                """, 201).get("id").asLong();
        send("GET", list, null, 403);
        send("POST", "/api/auth/logout", null, 204);
        login("customer");
        send("PUT", list + "/" + id, null, 204);
        send("POST", "/api/auth/logout", null, 204);
        login("customer");
        assertEquals(id, send("GET", list, null, 200).get(0).get("id").asLong());
        send("DELETE", list + "/" + id, null, 204);
        send("DELETE", list + "/" + id, null, 204);
        assertEquals(0, send("GET", list, null, 200).size());
    }
}
