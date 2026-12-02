package pl.realmadryt.cinema.user;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.test.util.ReflectionTestUtils;
import pl.realmadryt.cinema.common.ApiException;
import pl.realmadryt.cinema.user.api.dto.*;

/** Reguły serwisu kont, których nie da się wyrazić adnotacjami DTO. */
class UserServiceRulesTest {
    UserRepository users;
    UserService service;
    @BeforeEach void setUp() {
        users = mock(UserRepository.class);
        service = new UserService(users, PasswordEncoderFactories.createDelegatingPasswordEncoder());
        when(users.saveAndFlush(any(User.class))).thenAnswer(call -> call.getArgument(0));
    }
    static User user(long id, String email) {
        var u = new User("Anna", "Nowak", email, "hash", Role.CUSTOMER);
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    @Test void passwordLongerThan72BytesIsRejected() {
        String password = "ż".repeat(37); // 37 znaków, 74 bajty UTF-8
        var e = assertThrows(ApiException.class, () -> service.registerCustomer(new RegisterUserRequest("Anna", "Nowak", "anna@example.com", password)));
        assertEquals(HttpStatus.BAD_REQUEST, e.status());
        verify(users, never()).saveAndFlush(any());
    }
    @Test void namesAreTrimmedBeforeSaving() {
        var result = service.registerCustomer(new RegisterUserRequest("  Anna ", " Nowak  ", "anna@example.com", "secure-password"));
        assertEquals("Anna", result.firstName());
        assertEquals("Nowak", result.lastName());
    }
    @Test void adminCanCreateEmployeeButNotAnotherAdmin() {
        assertEquals(Role.EMPLOYEE, service.createUser(new CreateUserRequest("Jan", "Kowalski", "JAN@example.com", "secure-password", Role.EMPLOYEE)).role());
        var e = assertThrows(ApiException.class, () -> service.createUser(new CreateUserRequest("Jan", "Kowalski", "x@example.com", "secure-password", Role.ADMIN)));
        assertEquals(HttpStatus.BAD_REQUEST, e.status());
    }
    @Test void profileUpdateNormalizesEmailAndKeepsRole() {
        var own = user(1, "anna@example.com");
        when(users.findById(1L)).thenReturn(Optional.of(own));
        when(users.findByEmail("nowy@example.com")).thenReturn(Optional.empty());
        var result = service.updateOwn(1L, new UpdateUserRequest("Anna", "Nowa", " NOWY@Example.com "));
        assertEquals("nowy@example.com", result.email());
        assertEquals(Role.CUSTOMER, result.role());
    }
    @Test void profileUpdateToEmailOfOtherUserGivesConflict() {
        when(users.findById(1L)).thenReturn(Optional.of(user(1, "anna@example.com")));
        when(users.findByEmail("jan@example.com")).thenReturn(Optional.of(user(2, "jan@example.com")));
        var e = assertThrows(ApiException.class, () -> service.updateOwn(1L, new UpdateUserRequest("Anna", "Nowak", "jan@example.com")));
        assertEquals(HttpStatus.CONFLICT, e.status());
    }
    @Test void keepingOwnEmailIsAllowed() {
        var own = user(1, "anna@example.com");
        when(users.findById(1L)).thenReturn(Optional.of(own));
        when(users.findByEmail("anna@example.com")).thenReturn(Optional.of(own));
        assertEquals("anna@example.com", service.updateOwn(1L, new UpdateUserRequest("Anna", "Nowak", "Anna@example.com")).email());
    }
    @Test void missingUserGivesNotFound() {
        when(users.findById(9L)).thenReturn(Optional.empty());
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ApiException.class, () -> service.own(9L)).status());
    }
    @Test void adminCannotDeleteOwnAccount() {
        var e = assertThrows(ApiException.class, () -> service.delete(1L, 1L));
        assertEquals(HttpStatus.CONFLICT, e.status());
        verify(users, never()).delete(any());
    }
}
