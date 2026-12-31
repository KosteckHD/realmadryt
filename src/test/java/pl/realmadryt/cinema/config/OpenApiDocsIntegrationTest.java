package pl.realmadryt.cinema.config;

import static org.junit.jupiter.api.Assertions.*;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import org.junit.jupiter.api.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class OpenApiDocsIntegrationTest {
 static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17.7");
 static { POSTGRES.start(); }
 @DynamicPropertySource static void database(DynamicPropertyRegistry r){r.add("spring.datasource.url",POSTGRES::getJdbcUrl);r.add("spring.datasource.username",POSTGRES::getUsername);r.add("spring.datasource.password",POSTGRES::getPassword);}
 @AfterAll static void stop(){POSTGRES.stop();}
 @LocalServerPort int port;
 final HttpClient client=HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(10)).build();

 HttpResponse<String> get(String path)throws Exception {
  return client.send(HttpRequest.newBuilder(URI.create("http://localhost:"+port+path)).timeout(Duration.ofSeconds(10)).build(),HttpResponse.BodyHandlers.ofString());
 }

 @Test void openApiSpecIsPublicAndDescribesAllEndpoints()throws Exception {
  var response=get("/v3/api-docs");
  assertEquals(200,response.statusCode(),response.body());
  var body=response.body();
  for(String path:new String[]{"/api/auth/csrf","/api/auth/register","/api/auth/login","/api/auth/logout","/api/users/me","/api/users","/api/users/{id}"})
   assertTrue(body.contains("\""+path+"\""),"Brak ścieżki "+path);
  assertTrue(body.contains("X-CSRF-TOKEN"));
  assertTrue(body.contains("JSESSIONID"));
  var paths = new tools.jackson.databind.ObjectMapper().readTree(body).get("paths");
  for (String path : new String[]{"/api/movies", "/api/categories"}) {
   assertTrue(paths.get(path).get("get").get("security").isEmpty());
   assertTrue(paths.get(path + "/{id}").get("get").get("security").isEmpty());
   checkWrite(paths.get(path).get("post"));
   checkWrite(paths.get(path + "/{id}").get("put"));
   checkWrite(paths.get(path + "/{id}").get("delete"));
  }
  var list = paths.get("/api/users/me/selected-movies").get("get").get("security").get(0);
  assertTrue(list.has("session"));
  assertFalse(list.has("csrf"));
  var item = paths.get("/api/users/me/selected-movies/{movieId}");
  checkWrite(item.get("put"));
  checkWrite(item.get("delete"));
 }

 private void checkWrite(tools.jackson.databind.JsonNode operation) {
  var security = operation.get("security").get(0);
  assertTrue(security.has("session"));
  assertTrue(security.has("csrf"));
 }

 @Test void swaggerUiIsPublic()throws Exception {
  var response=get("/swagger-ui.html");
  assertEquals(200,response.statusCode());
  assertTrue(response.body().contains("swagger-ui"));
 }
}
