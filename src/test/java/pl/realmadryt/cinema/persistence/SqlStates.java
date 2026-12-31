package pl.realmadryt.cinema.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.sql.SQLException;
import org.junit.jupiter.api.function.Executable;
import org.springframework.dao.DataIntegrityViolationException;

/**
 * Pomocnicze asercje dla testów schematu. Sprawdzają nie tylko, że baza odrzuciła zapis,
 * ale też dlaczego: kod SQLSTATE odróżnia naruszenie CHECK, UNIQUE, NOT NULL i klucza obcego.
 * Dzięki temu test nie przejdzie przypadkiem, gdy zapis zostanie odrzucony z innego powodu.
 */
final class SqlStates {
    /** PostgreSQL: naruszenie NOT NULL. */
    static final String NOT_NULL = "23502";
    /** PostgreSQL: naruszenie klucza obcego. */
    static final String FOREIGN_KEY = "23503";
    /** PostgreSQL: naruszenie unikalności. */
    static final String UNIQUE = "23505";
    /** PostgreSQL: naruszenie ograniczenia CHECK. */
    static final String CHECK = "23514";

    private SqlStates() {
    }

    static void assertViolates(String expectedSqlState, Executable action) {
        var error = assertThrows(DataIntegrityViolationException.class, action);
        assertEquals(expectedSqlState, sqlState(error),
                () -> "Baza odrzuciła zapis z innego powodu: " + error.getMostSpecificCause().getMessage());
    }

    static String sqlState(Throwable error) {
        for (Throwable current = error; current != null; current = current.getCause()) {
            if (current instanceof SQLException sql && sql.getSQLState() != null) {
                return sql.getSQLState();
            }
        }
        return null;
    }
}
