package pl.realmadryt.cinema.movie;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import pl.realmadryt.cinema.common.ApiException;
import pl.realmadryt.cinema.movie.api.dto.CategoryRequest;

class CategoryServiceTest {
    @Test
    void rejectsBlankAndNormalizesBeforeCheckingDuplicates() {
        var categories = mock(CategoryRepository.class);
        var service = new CategoryService(categories);
        assertThrows(IllegalArgumentException.class, () -> service.create(new CategoryRequest(" ")));
        when(categories.existsByNameIgnoreCase("DRAMAT")).thenReturn(true);
        var error = assertThrows(ApiException.class, () -> service.create(new CategoryRequest(" DRAMAT ")));
        assertEquals(HttpStatus.CONFLICT, error.status());
        verify(categories, never()).saveAndFlush(any());
    }
}
