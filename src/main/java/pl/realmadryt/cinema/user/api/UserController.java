package pl.realmadryt.cinema.user.api;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.*;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.*;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import pl.realmadryt.cinema.security.CinemaPrincipal;
import pl.realmadryt.cinema.user.UserService;
import pl.realmadryt.cinema.user.api.dto.*;
@Tag(name="Użytkownicy",description="Własne konto oraz administracja kontami (rola ADMIN)")
@RestController @RequestMapping("/api/users")
public class UserController {
 private static final String PROBLEM="application/problem+json";
 private static final String PROBLEM_REF="#/components/schemas/ProblemDetail";
 private final UserService service;
 public UserController(UserService service){this.service=service;}
 @Operation(summary="Własne konto")
 @ApiResponse(responseCode="200",description="Dane zalogowanego użytkownika")
 @GetMapping("/me") UserResponse me(@Parameter(hidden=true) @AuthenticationPrincipal CinemaPrincipal p){return service.own(p.id());}
 @Operation(summary="Edycja własnego konta")
 @ApiResponse(responseCode="200",description="Zaktualizowano")
 @ApiResponse(responseCode="400",description="Niepoprawne dane wejściowe",content=@Content(mediaType=PROBLEM,schema=@Schema(ref=PROBLEM_REF)))
 @ApiResponse(responseCode="409",description="Adres e-mail jest zajęty",content=@Content(mediaType=PROBLEM,schema=@Schema(ref=PROBLEM_REF)))
 @PutMapping("/me") UserResponse me(@Parameter(hidden=true) @AuthenticationPrincipal CinemaPrincipal p,@Valid @RequestBody UpdateUserRequest r){return service.updateOwn(p.id(),r);}
 @Operation(summary="Utworzenie konta (ADMIN)",description="Rola `CUSTOMER` lub `EMPLOYEE`; utworzenie kolejnego `ADMIN` jest zabronione.")
 @ApiResponse(responseCode="201",description="Utworzono konto")
 @ApiResponse(responseCode="400",description="Niepoprawne dane wejściowe",content=@Content(mediaType=PROBLEM,schema=@Schema(ref=PROBLEM_REF)))
 @ApiResponse(responseCode="403",description="Brak roli ADMIN lub niepoprawny token CSRF",content=@Content(mediaType=PROBLEM,schema=@Schema(ref=PROBLEM_REF)))
 @ApiResponse(responseCode="409",description="Adres e-mail jest zajęty",content=@Content(mediaType=PROBLEM,schema=@Schema(ref=PROBLEM_REF)))
 @PostMapping ResponseEntity<UserResponse> create(@Valid @RequestBody CreateUserRequest r){UserResponse u=service.createUser(r);return ResponseEntity.status(HttpStatus.CREATED).body(u);}
 @Operation(summary="Lista kont (ADMIN)",description="Stronicowanie: `page` (od 0), `size` (domyślnie 20), `sort` np. `email,asc`.")
 @ApiResponse(responseCode="200",description="Strona kont")
 @ApiResponse(responseCode="403",description="Brak roli ADMIN",content=@Content(mediaType=PROBLEM,schema=@Schema(ref=PROBLEM_REF)))
 @GetMapping Page<UserResponse> list(@ParameterObject @PageableDefault(size=20) Pageable pageable){return service.list(pageable);}
 @Operation(summary="Szczegóły konta (ADMIN)")
 @ApiResponse(responseCode="200",description="Dane konta")
 @ApiResponse(responseCode="403",description="Brak roli ADMIN",content=@Content(mediaType=PROBLEM,schema=@Schema(ref=PROBLEM_REF)))
 @ApiResponse(responseCode="404",description="Nie znaleziono użytkownika",content=@Content(mediaType=PROBLEM,schema=@Schema(ref=PROBLEM_REF)))
 @GetMapping("/{id}") UserResponse get(@PathVariable Long id){return service.find(id);}
 @Operation(summary="Edycja konta (ADMIN)")
 @ApiResponse(responseCode="200",description="Zaktualizowano")
 @ApiResponse(responseCode="400",description="Niepoprawne dane wejściowe",content=@Content(mediaType=PROBLEM,schema=@Schema(ref=PROBLEM_REF)))
 @ApiResponse(responseCode="403",description="Brak roli ADMIN lub niepoprawny token CSRF",content=@Content(mediaType=PROBLEM,schema=@Schema(ref=PROBLEM_REF)))
 @ApiResponse(responseCode="404",description="Nie znaleziono użytkownika",content=@Content(mediaType=PROBLEM,schema=@Schema(ref=PROBLEM_REF)))
 @ApiResponse(responseCode="409",description="Adres e-mail jest zajęty",content=@Content(mediaType=PROBLEM,schema=@Schema(ref=PROBLEM_REF)))
 @PutMapping("/{id}") UserResponse update(@PathVariable Long id,@Valid @RequestBody UpdateUserRequest r){return service.update(id,r);}
 @Operation(summary="Usunięcie konta (ADMIN)")
 @ApiResponse(responseCode="204",description="Usunięto")
 @ApiResponse(responseCode="403",description="Brak roli ADMIN lub niepoprawny token CSRF",content=@Content(mediaType=PROBLEM,schema=@Schema(ref=PROBLEM_REF)))
 @ApiResponse(responseCode="404",description="Nie znaleziono użytkownika",content=@Content(mediaType=PROBLEM,schema=@Schema(ref=PROBLEM_REF)))
 @ApiResponse(responseCode="409",description="Próba usunięcia własnego konta lub naruszenie ograniczeń danych",content=@Content(mediaType=PROBLEM,schema=@Schema(ref=PROBLEM_REF)))
 @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) void delete(@PathVariable Long id,@Parameter(hidden=true) @AuthenticationPrincipal CinemaPrincipal p){service.delete(id,p.id());}
}
