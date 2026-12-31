package pl.realmadryt.cinema.movie;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import pl.realmadryt.cinema.common.ApiException;
import pl.realmadryt.cinema.movie.api.dto.MovieRequest;

class MovieServiceTest {
    private final MovieRepository movies = mock(MovieRepository.class);
    private final CategoryRepository categories = mock(CategoryRepository.class);
    private final MovieService service = new MovieService(movies, categories);

    @Test
    void editValidatesBeforeChangingDetails() {
        var movie = new Movie("Film", null, 90);
        assertThrows(IllegalArgumentException.class, () -> movie.updateDetails("  ", null, 90));
        assertThrows(IllegalArgumentException.class, () -> movie.updateDetails("Inny", null, 0));
        assertEquals("Film", movie.getTitle());
        when(movies.findById(1L)).thenReturn(java.util.Optional.of(movie));
        var result = service.update(1L, new MovieRequest(" Nowy ", "Opis", 120, Set.of()));
        assertEquals("Nowy", result.title());
        assertEquals(120, result.durationMinutes());
    }

    @Test
    void missingCategoryRejectsEntireRequest() {
        var request = new MovieRequest("Film", null, 100, Set.of(1L, 2L));
        var error = assertThrows(ApiException.class, () -> service.create(request));
        assertEquals(HttpStatus.NOT_FOUND, error.status());
        verifyNoInteractions(movies);
    }
}
