package pl.realmadryt.cinema.movie.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import pl.realmadryt.cinema.movie.CategoryService;
import pl.realmadryt.cinema.movie.api.dto.*;

@RestController
@RequestMapping("/api/categories")
@Tag(name = "Kategorie", description = "Odczyt publiczny. Zapis dla EMPLOYEE i ADMIN.")
public class CategoryController {
    private final CategoryService service;

    public CategoryController(CategoryService service) {
        this.service = service;
    }

    @GetMapping
    @ApiResponse(responseCode = "200", description = "Lista wyników")
    @Operation(summary = "Wyświetl kategorie")
    @ApiResponse(responseCode = "400", description = "Niepoprawne parametry wyszukiwania")
    public Page<CategoryResponse> list(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return service.list(PageRequest.of(page, size, Sort.by("name", "id")));
    }

    @GetMapping("/{id}")
    @ApiResponse(responseCode = "200", description = "Szczegóły")
    @Operation(summary = "Pobierz kategorię")
    @ApiResponse(responseCode = "404", description = "Brak zasobu")
    public CategoryResponse find(@PathVariable @Positive Long id) {
        return service.find(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Dodaj kategorię")
    @ApiResponse(responseCode = "201", description = "Utworzono")
    @ApiResponse(responseCode = "400", description = "Niepoprawne dane")
    @ApiResponse(responseCode = "409", description = "Nazwa jest zajęta")
    public CategoryResponse create(@Valid @RequestBody CategoryRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @ApiResponse(responseCode = "200", description = "Zaktualizowano")
    @Operation(summary = "Edytuj kategorię")
    @ApiResponse(responseCode = "400", description = "Niepoprawne dane")
    @ApiResponse(responseCode = "404", description = "Brak zasobu")
    @ApiResponse(responseCode = "409", description = "Konflikt danych")
    public CategoryResponse update(@PathVariable @Positive Long id, @Valid @RequestBody CategoryRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Usuń kategorię")
    @ApiResponse(responseCode = "204", description = "Usunięto")
    @ApiResponse(responseCode = "404", description = "Brak zasobu")
    public void delete(@PathVariable @Positive Long id) {
        service.delete(id);
    }
}
