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
import pl.realmadryt.cinema.movie.MovieService;
import pl.realmadryt.cinema.movie.api.dto.*;

@RestController
@RequestMapping("/api/movies")
@Tag(name = "Filmy", description = "Odczyt publiczny. Zapis dla EMPLOYEE i ADMIN.")
public class MovieController {
    private final MovieService service;

    public MovieController(MovieService service) {
        this.service = service;
    }

    @GetMapping
    @ApiResponse(responseCode = "200", description = "Lista wyników")
    @Operation(summary = "Wyszukaj filmy")
    @ApiResponse(responseCode = "400", description = "Niepoprawne parametry wyszukiwania")
    public Page<MovieResponse> list(
            @Valid @ParameterObject @ModelAttribute MovieFilter filter,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return service.list(filter, PageRequest.of(page, size, Sort.by("title", "id")));
    }

    @GetMapping("/{id}")
    @ApiResponse(responseCode = "200", description = "Szczegóły")
    @Operation(summary = "Pobierz film")
    @ApiResponse(responseCode = "404", description = "Brak zasobu")
    public MovieResponse find(@PathVariable @Positive Long id) {
        return service.find(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Dodaj film")
    @ApiResponse(responseCode = "201", description = "Utworzono")
    @ApiResponse(responseCode = "400", description = "Niepoprawne dane")
    @ApiResponse(responseCode = "404", description = "Brak kategorii")
    public MovieResponse create(@Valid @RequestBody MovieRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @ApiResponse(responseCode = "200", description = "Zaktualizowano")
    @Operation(summary = "Edytuj film")
    @ApiResponse(responseCode = "400", description = "Niepoprawne dane")
    @ApiResponse(responseCode = "404", description = "Brak zasobu")
    @ApiResponse(responseCode = "409", description = "Konflikt danych")
    public MovieResponse update(@PathVariable @Positive Long id, @Valid @RequestBody MovieRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Usuń film")
    @ApiResponse(responseCode = "204", description = "Usunięto")
    @ApiResponse(responseCode = "404", description = "Brak zasobu")
    @ApiResponse(responseCode = "409", description = "Film ma przypisane seanse")
    public void delete(@PathVariable @Positive Long id) {
        service.delete(id);
    }
}
