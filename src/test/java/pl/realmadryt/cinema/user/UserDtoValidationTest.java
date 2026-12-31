package pl.realmadryt.cinema.user;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import pl.realmadryt.cinema.user.api.dto.*;

/** Walidacja DTO kont (Bean Validation) i kontrakt pól, bez uruchamiania Springa ani bazy. */
class UserDtoValidationTest {
    static ValidatorFactory factory;
    static Validator validator;
    @BeforeAll static void setUp() { factory = Validation.buildDefaultValidatorFactory(); validator = factory.getValidator(); }
    @AfterAll static void tearDown() { factory.close(); }

    static Set<String> invalidFields(Object dto) {
        return validator.validate(dto).stream().map(v -> v.getPropertyPath().toString()).collect(Collectors.toSet());
    }
    static Set<String> components(Class<? extends Record> type) {
        return Arrays.stream(type.getRecordComponents()).map(c -> c.getName()).collect(Collectors.toSet());
    }

    @Test void correctRegistrationIsValid() {
        assertTrue(invalidFields(new RegisterUserRequest("Anna", "Nowak", "anna@example.com", "secure-password")).isEmpty());
    }
    @Test void blankOrMissingNamesAreRejected() {
        assertEquals(Set.of("firstName", "lastName"), invalidFields(new RegisterUserRequest("   ", null, "anna@example.com", "secure-password")));
    }
    @Test void namesLongerThan100CharactersAreRejected() {
        String tooLong = "a".repeat(101);
        assertEquals(Set.of("firstName", "lastName"), invalidFields(new UpdateUserRequest(tooLong, tooLong, "anna@example.com")));
        assertTrue(invalidFields(new UpdateUserRequest("a".repeat(100), "b".repeat(100), "anna@example.com")).isEmpty());
    }
    @Test void invalidOrTooLongEmailIsRejected() {
        assertEquals(Set.of("email"), invalidFields(new RegisterUserRequest("Anna", "Nowak", "wrong-address", "secure-password")));
        assertEquals(Set.of("email"), invalidFields(new RegisterUserRequest("Anna", "Nowak", " ", "secure-password")));
        String longEmail = "a".repeat(64) + "@" + "b".repeat(63) + "." + "c".repeat(63) + "." + "d".repeat(63) + ".pl";
        assertTrue(longEmail.length() > 254);
        assertTrue(invalidFields(new UpdateUserRequest("Anna", "Nowak", longEmail)).contains("email"));
    }
    @Test void passwordMustHaveAtLeast12Characters() {
        assertEquals(Set.of("password"), invalidFields(new RegisterUserRequest("Anna", "Nowak", "anna@example.com", "short-pass1")));
        assertEquals(Set.of("password"), invalidFields(new RegisterUserRequest("Anna", "Nowak", "anna@example.com", null)));
        assertTrue(invalidFields(new RegisterUserRequest("Anna", "Nowak", "anna@example.com", "123456789012")).isEmpty());
    }
    @Test void administrativeCreationRequiresRole() {
        assertEquals(Set.of("role"), invalidFields(new CreateUserRequest("Jan", "Kowalski", "jan@example.com", "secure-password", null)));
        assertTrue(invalidFields(new CreateUserRequest("Jan", "Kowalski", "jan@example.com", "secure-password", Role.EMPLOYEE)).isEmpty());
    }
    @Test void contractFieldsMatchArchitecture() {
        assertEquals(Set.of("firstName", "lastName", "email", "password"), components(RegisterUserRequest.class));
        assertEquals(Set.of("firstName", "lastName", "email", "password", "role"), components(CreateUserRequest.class));
        assertEquals(Set.of("firstName", "lastName", "email"), components(UpdateUserRequest.class));
        assertEquals(Set.of("id", "firstName", "lastName", "email", "role", "createdAt"), components(UserResponse.class));
    }
    @Test void responseNeverExposesPasswordHash() {
        var user = new User("Anna", "Nowak", "anna@example.com", "{bcrypt}secret-hash", Role.CUSTOMER);
        var response = UserResponse.from(user);
        assertEquals("anna@example.com", response.email());
        assertEquals(Role.CUSTOMER, response.role());
        assertFalse(response.toString().contains("secret-hash"));
    }
}
