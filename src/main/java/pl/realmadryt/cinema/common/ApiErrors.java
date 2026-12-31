package pl.realmadryt.cinema.common;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.converter.HttpMessageNotReadableException;
@RestControllerAdvice
public class ApiErrors {
 @ExceptionHandler(org.springframework.web.method.annotation.HandlerMethodValidationException.class)
 ProblemDetail invalidParameters() {
  return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Niepoprawne parametry żądania.");
 }
 @ExceptionHandler(ApiException.class) ProblemDetail api(ApiException e){return ProblemDetail.forStatusAndDetail(e.status(),e.getMessage());}
 @ExceptionHandler(DataIntegrityViolationException.class) ProblemDetail conflict(DataIntegrityViolationException e){return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,"Operacja narusza ograniczenia danych.");}
 @ExceptionHandler(MethodArgumentNotValidException.class) ProblemDetail invalid(MethodArgumentNotValidException e){ProblemDetail p=ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,"Niepoprawne dane wejściowe.");p.setProperty("fields",e.getBindingResult().getFieldErrors().stream().map(x->x.getField()+": "+x.getDefaultMessage()).toList());return p;}
 @ExceptionHandler(HttpMessageNotReadableException.class) ProblemDetail malformed(HttpMessageNotReadableException e){return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,"Niepoprawny format żądania lub nieznane pole.");}
}
