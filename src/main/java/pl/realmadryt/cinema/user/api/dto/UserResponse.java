package pl.realmadryt.cinema.user.api.dto;
import java.time.Instant;
import pl.realmadryt.cinema.user.Role;
import pl.realmadryt.cinema.user.User;
public record UserResponse(Long id,String firstName,String lastName,String email,Role role,Instant createdAt) {
 public static UserResponse from(User u){return new UserResponse(u.getId(),u.getFirstName(),u.getLastName(),u.getEmail(),u.getRole(),u.getCreatedAt());}
}
