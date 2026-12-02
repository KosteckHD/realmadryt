package pl.realmadryt.cinema.user;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import pl.realmadryt.cinema.common.ApiException;
import pl.realmadryt.cinema.user.api.dto.RegisterUserRequest;

class UserServiceTest {
    @Test
    void registrationNormalizesEmailHashesPasswordAndAssignsCustomer() {
        var repository = mock(UserRepository.class);
        var encoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();
        when(repository.saveAndFlush(any(User.class))).thenAnswer(call -> call.getArgument(0));
        var service = new UserService(repository, encoder);
        var result = service.registerCustomer(new RegisterUserRequest("Anna", "Nowak", "  ANNA@example.com ", "secure-password"));
        var capture = org.mockito.ArgumentCaptor.forClass(User.class);
        verify(repository).saveAndFlush(capture.capture());
        var saved = capture.getValue();
        assertEquals("anna@example.com", result.email());
        assertEquals(Role.CUSTOMER, result.role());
        assertNotEquals("secure-password", saved.getPasswordHash());
        assertTrue(encoder.matches("secure-password", saved.getPasswordHash()));
    }

    @Test
    void duplicateEmailIsRejected() {
        var repository = mock(UserRepository.class);
        when(repository.existsByEmail("anna@example.com")).thenReturn(true);
        var service = new UserService(repository, PasswordEncoderFactories.createDelegatingPasswordEncoder());
        assertThrows(ApiException.class, () -> service.registerCustomer(new RegisterUserRequest("Anna", "Nowak", "anna@example.com", "secure-password")));
        verify(repository, never()).saveAndFlush(any());
    }
}
