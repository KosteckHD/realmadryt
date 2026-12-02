package pl.realmadryt.cinema.security;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import pl.realmadryt.cinema.user.UserService;
import pl.realmadryt.cinema.user.api.dto.*;
@RestController @RequestMapping("/api/auth")
public class AuthController {
 private final UserService users;
 public AuthController(UserService users){this.users=users;}
 @GetMapping("/csrf") CsrfToken csrf(CsrfToken token){return token;}
 @PostMapping("/register") ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterUserRequest request){return ResponseEntity.status(HttpStatus.CREATED).body(users.registerCustomer(request));}
}
