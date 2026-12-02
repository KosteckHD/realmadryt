package pl.realmadryt.cinema.security;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import pl.realmadryt.cinema.user.Role;
import pl.realmadryt.cinema.user.User;

class CinemaPrincipalTest {
    @Test
    void erasesPasswordWithoutLosingIdentityAndPermissions() {
        var user = new User("Anna", "Nowak", "anna@example.com", "encoded-password", Role.CUSTOMER);
        var principal = CinemaPrincipal.from(user);
        assertEquals("encoded-password", principal.getPassword());
        principal.eraseCredentials();
        assertNull(principal.getPassword());
        assertEquals("anna@example.com", principal.getUsername());
        assertTrue(principal.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_CUSTOMER")));
    }
}
