package pl.realmadryt.cinema.user.api;
import jakarta.validation.Valid;
import org.springframework.data.domain.*;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import pl.realmadryt.cinema.security.CinemaPrincipal;
import pl.realmadryt.cinema.user.UserService;
import pl.realmadryt.cinema.user.api.dto.*;
@RestController @RequestMapping("/api/users")
public class UserController {
 private final UserService service;
 public UserController(UserService service){this.service=service;}
 @GetMapping("/me") UserResponse me(@AuthenticationPrincipal CinemaPrincipal p){return service.own(p.id());}
 @PutMapping("/me") UserResponse me(@AuthenticationPrincipal CinemaPrincipal p,@Valid @RequestBody UpdateUserRequest r){return service.updateOwn(p.id(),r);}
 @PostMapping ResponseEntity<UserResponse> create(@Valid @RequestBody CreateUserRequest r){UserResponse u=service.createUser(r);return ResponseEntity.status(HttpStatus.CREATED).body(u);}
 @GetMapping Page<UserResponse> list(@PageableDefault(size=20) Pageable pageable){return service.list(pageable);}
 @GetMapping("/{id}") UserResponse get(@PathVariable Long id){return service.find(id);}
 @PutMapping("/{id}") UserResponse update(@PathVariable Long id,@Valid @RequestBody UpdateUserRequest r){return service.update(id,r);}
 @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) void delete(@PathVariable Long id,@AuthenticationPrincipal CinemaPrincipal p){service.delete(id,p.id());}
}
