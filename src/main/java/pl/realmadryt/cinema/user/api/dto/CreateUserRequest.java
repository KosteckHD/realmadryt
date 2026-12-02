package pl.realmadryt.cinema.user.api.dto;
import jakarta.validation.constraints.*;
import pl.realmadryt.cinema.user.Role;
public record CreateUserRequest(@NotBlank @Size(max=100) String firstName, @NotBlank @Size(max=100) String lastName, @NotBlank @Email @Size(max=254) String email, @NotNull @Size(min=12) String password, @NotNull Role role) {}
