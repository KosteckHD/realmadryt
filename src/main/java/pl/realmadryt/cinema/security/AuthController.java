package pl.realmadryt.cinema.security;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.*;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import pl.realmadryt.cinema.user.UserService;
import pl.realmadryt.cinema.user.api.dto.*;
@Tag(name="Uwierzytelnianie")
@RestController @RequestMapping("/api/auth")
public class AuthController {
 private final UserService users;
 public AuthController(UserService users){this.users=users;}
 @Operation(summary="Pobranie tokena CSRF",description="Zwraca token CSRF powiązany z sesją; jego wartość należy wysyłać w nagłówku wskazanym przez `headerName`.")
 @ApiResponse(responseCode="200",description="Token CSRF",content=@Content(schema=@Schema(example="{\"token\":\"…\",\"parameterName\":\"_csrf\",\"headerName\":\"X-CSRF-TOKEN\"}")))
 @GetMapping("/csrf") CsrfToken csrf(CsrfToken token){return token;}
 @Operation(summary="Rejestracja klienta",description="Tworzy konto z rolą `CUSTOMER`. Nie loguje automatycznie.")
 @ApiResponse(responseCode="201",description="Utworzono konto")
 @ApiResponse(responseCode="400",description="Niepoprawne dane wejściowe",content=@Content(mediaType="application/problem+json",schema=@Schema(ref="#/components/schemas/ProblemDetail")))
 @ApiResponse(responseCode="409",description="Adres e-mail jest zajęty",content=@Content(mediaType="application/problem+json",schema=@Schema(ref="#/components/schemas/ProblemDetail")))
 @PostMapping("/register") ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterUserRequest request){return ResponseEntity.status(HttpStatus.CREATED).body(users.registerCustomer(request));}
}
