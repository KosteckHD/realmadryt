package pl.realmadryt.cinema.config;

import java.util.List;
import java.util.Set;
import io.swagger.v3.oas.models.*;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.*;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.*;
import io.swagger.v3.oas.models.security.*;
import io.swagger.v3.oas.models.tags.Tag;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.*;

/**
 * Konfiguracja automatycznej dokumentacji OpenAPI (Swagger UI pod /swagger-ui.html).
 * Wymagania bezpieczeństwa (sesja, CSRF) nadawane są automatycznie każdej operacji,
 * więc nowe kontrolery nie wymagają dodatkowej konfiguracji.
 */
@Configuration
public class OpenApiConfig {
 static final String SESSION="session";
 static final String CSRF="csrf";
 static final String AUTH_TAG="Uwierzytelnianie";
 /** Operacje dostępne bez zalogowania (ścieżka bez prefiksu metody). */
 private static final Set<String> PUBLIC_PATHS=Set.of("/api/auth/csrf","/api/auth/register","/api/auth/login");

 @Bean OpenAPI cinemaOpenApi(){
  return new OpenAPI()
   .info(new Info().title("System obsługi kina — API").version("M2").description("""
     Uwierzytelnianie oparte jest na sesji (cookie `JSESSIONID`) i ochronie CSRF.

     **Jak korzystać z „Try it out”:**
     1. Wywołaj `GET /api/auth/csrf` i skopiuj wartość pola `token`.
     2. Kliknij **Authorize** i wklej token w polu `csrf` (nagłówek `X-CSRF-TOKEN`).
     3. Wywołaj `POST /api/auth/login` — przeglądarka zapamięta cookie sesji.
     4. Po zalogowaniu token CSRF zmienia się: powtórz kroki 1–2.

     Błędy zwracane są w formacie `application/problem+json` (RFC 9457).
     """))
   .addTagsItem(new Tag().name(AUTH_TAG).description("Sesja, CSRF, rejestracja, logowanie"))
   .components(new Components()
    .addSecuritySchemes(SESSION,new SecurityScheme().type(SecurityScheme.Type.APIKEY).in(SecurityScheme.In.COOKIE).name("JSESSIONID")
     .description("Cookie sesji ustawiane po zalogowaniu. W Swagger UI przeglądarka wysyła je automatycznie."))
    .addSecuritySchemes(CSRF,new SecurityScheme().type(SecurityScheme.Type.APIKEY).in(SecurityScheme.In.HEADER).name("X-CSRF-TOKEN")
     .description("Token z `GET /api/auth/csrf`; wymagany dla POST/PUT/DELETE."))
    .addSchemas("ProblemDetail",new ObjectSchema()
     .addProperty("type",new StringSchema().example("about:blank"))
     .addProperty("title",new StringSchema().example("Bad Request"))
     .addProperty("status",new IntegerSchema().example(400))
     .addProperty("detail",new StringSchema().example("Niepoprawne dane wejściowe."))
     .addProperty("instance",new StringSchema().example("/api/users"))
     .addProperty("fields",new ArraySchema().items(new StringSchema()).example(List.of("email: must be a well-formed email address")))));
 }

 /** Dokumentuje endpointy obsługiwane przez filtry Spring Security (niewidoczne dla skanera kontrolerów). */
 @Bean OpenApiCustomizer securityFilterEndpoints(){
  return api->{
   api.path("/api/auth/login",new PathItem().post(new Operation().addTagsItem(AUTH_TAG).operationId("login")
    .summary("Logowanie").description("Tworzy sesję. Wymaga tokena CSRF. Po sukcesie należy pobrać nowy token CSRF.")
    .requestBody(new RequestBody().required(true).content(new Content().addMediaType("application/x-www-form-urlencoded",new MediaType().schema(new ObjectSchema()
     .addProperty("email",new StringSchema().format("email").example("admin@example.test"))
     .addProperty("password",new StringSchema().format("password"))
     .required(List.of("email","password"))))))
    .responses(new ApiResponses()
     .addApiResponse("204",new ApiResponse().description("Zalogowano, ustawiono cookie sesji"))
     .addApiResponse("401",problem("Błędny e-mail lub hasło"))
     .addApiResponse("403",problem("Brak lub niepoprawny token CSRF")))));
   api.path("/api/auth/logout",new PathItem().post(new Operation().addTagsItem(AUTH_TAG).operationId("logout")
    .summary("Wylogowanie").description("Unieważnia sesję.")
    .responses(new ApiResponses()
     .addApiResponse("204",new ApiResponse().description("Wylogowano"))
     .addApiResponse("403",problem("Brak lub niepoprawny token CSRF")))));
   applySecurityRequirements(api);
  };
 }

 /** Nadaje każdej operacji wymagania: sesja (poza publicznymi) oraz CSRF (dla metod modyfikujących). */
 static void applySecurityRequirements(OpenAPI api){
  api.getPaths().forEach((path,item)->item.readOperationsMap().forEach((method,op)->{
   boolean mutating=method!=PathItem.HttpMethod.GET&&method!=PathItem.HttpMethod.HEAD&&method!=PathItem.HttpMethod.OPTIONS;
   var requirement=new SecurityRequirement();
   boolean publicRead = method == PathItem.HttpMethod.GET && Set.of(
     "/api/movies", "/api/movies/{id}", "/api/categories", "/api/categories/{id}").contains(path);
   boolean requiresSession = !publicRead && !PUBLIC_PATHS.contains(path);
   if(requiresSession)requirement.addList(SESSION);
   if(mutating)requirement.addList(CSRF);
   op.setSecurity(requirement.isEmpty()?List.of():List.of(requirement));
   if(requiresSession&&op.getResponses()!=null&&!op.getResponses().containsKey("401"))op.getResponses().addApiResponse("401",problem("Brak zalogowania"));
   if(mutating&&op.getResponses()!=null&&!op.getResponses().containsKey("403"))op.getResponses().addApiResponse("403",problem("Brak uprawnień lub niepoprawny token CSRF"));
  }));
 }

 static ApiResponse problem(String description){
  return new ApiResponse().description(description).content(new Content().addMediaType("application/problem+json",
   new MediaType().schema(new Schema<>().$ref("#/components/schemas/ProblemDetail"))));
 }
}
