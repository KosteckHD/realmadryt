package pl.realmadryt.cinema.movie.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import pl.realmadryt.cinema.movie.SelectedMovieService;
import pl.realmadryt.cinema.movie.api.dto.MovieResponse;
import pl.realmadryt.cinema.security.CinemaPrincipal;

@RestController
@RequestMapping("/api/users/me/selected-movies")
@Tag(name = "Wybrane filmy", description = "Prywatna lista do 20 filmów dla CUSTOMER")
public class SelectedMovieController {
    private final SelectedMovieService service;

    public SelectedMovieController(SelectedMovieService service) {
        this.service = service;
    }

    @GetMapping
    @ApiResponse(responseCode = "200", description = "Lista wyników")
    @Operation(summary = "Pobierz własną listę")
    @ApiResponse(responseCode = "403", description = "Wymagana rola CUSTOMER")
    public List<MovieResponse> listOwn(@Parameter(hidden = true) @AuthenticationPrincipal CinemaPrincipal principal) {
        return service.listOwn(principal.id());
    }

    @PutMapping("/{movieId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Dodaj film do listy")
    @ApiResponse(responseCode = "204", description = "Film jest na liście")
    @ApiResponse(responseCode = "404", description = "Brak filmu")
    @ApiResponse(responseCode = "409", description = "Lista zawiera już 20 filmów")
    public void select(@Parameter(hidden = true) @AuthenticationPrincipal CinemaPrincipal principal,
                       @PathVariable @Positive Long movieId) {
        service.select(principal.id(), movieId);
    }

    @DeleteMapping("/{movieId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Usuń film z listy")
    @ApiResponse(responseCode = "204", description = "Filmu nie ma na liście")
    public void remove(@Parameter(hidden = true) @AuthenticationPrincipal CinemaPrincipal principal,
                       @PathVariable @Positive Long movieId) {
        service.remove(principal.id(), movieId);
    }
}
