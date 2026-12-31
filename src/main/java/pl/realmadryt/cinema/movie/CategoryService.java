package pl.realmadryt.cinema.movie;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.realmadryt.cinema.common.ApiException;
import pl.realmadryt.cinema.movie.api.dto.*;

@Service
@Transactional(readOnly = true)
public class CategoryService {
    private final CategoryRepository categories;

    public CategoryService(CategoryRepository categories) {
        this.categories = categories;
    }

    public Page<CategoryResponse> list(Pageable page) {
        return categories.findAll(page).map(CategoryResponse::from);
    }

    public CategoryResponse find(Long id) {
        return CategoryResponse.from(getRequired(id));
    }

    @Transactional
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'ADMIN')")
    public CategoryResponse create(CategoryRequest request) {
        var category = new Category(request.name());
        if (categories.existsByNameIgnoreCase(category.getName())) {
            throw duplicate();
        }
        return CategoryResponse.from(categories.saveAndFlush(category));
    }

    @Transactional
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'ADMIN')")
    public CategoryResponse update(Long id, CategoryRequest request) {
        var category = getRequired(id);
        category.rename(request.name());
        if (categories.existsByNameIgnoreCaseAndIdNot(category.getName(), id)) {
            throw duplicate();
        }
        categories.flush();
        return CategoryResponse.from(category);
    }

    @Transactional
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'ADMIN')")
    public void delete(Long id) {
        categories.delete(getRequired(id));
        categories.flush();
    }

    private Category getRequired(Long id) {
        return categories.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Nie znaleziono kategorii."));
    }

    private ApiException duplicate() {
        return new ApiException(HttpStatus.CONFLICT, "Kategoria o tej nazwie już istnieje.");
    }
}
