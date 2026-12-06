package pl.realmadryt.cinema.user.api.dto;
import jakarta.validation.constraints.*;
public record UpdateUserRequest(@NotBlank @Size(max=100) String firstName, @NotBlank @Size(max=100) String lastName, @NotBlank @Email @Size(max=254) String email) {}
