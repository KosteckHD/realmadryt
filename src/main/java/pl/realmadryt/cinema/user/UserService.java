package pl.realmadryt.cinema.user;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.realmadryt.cinema.common.ApiException;
import pl.realmadryt.cinema.user.api.dto.*;
@Service
@Transactional
public class UserService {
 private final UserRepository users; private final PasswordEncoder passwords;
 public UserService(UserRepository users,PasswordEncoder passwords){this.users=users;this.passwords=passwords;}
 private static String email(String value){return value.trim().toLowerCase(Locale.ROOT);}
 private void validatePassword(String value){if(value.getBytes(StandardCharsets.UTF_8).length>72)throw new ApiException(HttpStatus.BAD_REQUEST,"Hasło przekracza 72 bajty UTF-8.");}
 private User create(String first,String last,String mail,String password,Role role){validatePassword(password);String normalized=email(mail);if(users.existsByEmail(normalized))throw new ApiException(HttpStatus.CONFLICT,"Adres e-mail jest zajęty.");return users.saveAndFlush(new User(first.trim(),last.trim(),normalized,passwords.encode(password),role));}
 public UserResponse registerCustomer(RegisterUserRequest r){return UserResponse.from(create(r.firstName(),r.lastName(),r.email(),r.password(),Role.CUSTOMER));}
 @PreAuthorize("hasRole('ADMIN')") public UserResponse createUser(CreateUserRequest r){if(r.role()==Role.ADMIN)throw new ApiException(HttpStatus.BAD_REQUEST,"Nie można utworzyć kolejnego administratora.");return UserResponse.from(create(r.firstName(),r.lastName(),r.email(),r.password(),r.role()));}
 @Transactional(readOnly=true) public User get(Long id){return users.findById(id).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Nie znaleziono użytkownika."));}
 @PreAuthorize("hasRole('ADMIN')") @Transactional(readOnly=true) public UserResponse find(Long id){return UserResponse.from(get(id));}
 @PreAuthorize("hasRole('ADMIN')") @Transactional(readOnly=true) public Page<UserResponse> list(Pageable page){return users.findAll(page).map(UserResponse::from);}
 public UserResponse own(Long id){return UserResponse.from(get(id));}
 public UserResponse updateOwn(Long id,UpdateUserRequest r){User u=get(id);String mail=email(r.email());users.findByEmail(mail).filter(other->!other.getId().equals(id)).ifPresent(other->{throw new ApiException(HttpStatus.CONFLICT,"Adres e-mail jest zajęty.");});u.changeContactDetails(r.firstName().trim(),r.lastName().trim(),mail);return UserResponse.from(users.saveAndFlush(u));}
 @PreAuthorize("hasRole('ADMIN')") public UserResponse update(Long id,UpdateUserRequest r){return updateOwn(id,r);}
 @PreAuthorize("hasRole('ADMIN')") public void delete(Long id,Long actor){if(id.equals(actor))throw new ApiException(HttpStatus.CONFLICT,"Nie można usunąć własnego konta administratora.");users.delete(get(id));users.flush();}
}
