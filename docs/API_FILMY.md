# API filmów, kategorii i listy klienta

Moduł M2 udostępnia 13 operacji HTTP. Przykłady można wykonać w Swagger UI pod `/swagger-ui.html`. Schemat OpenAPI jest dostępny pod `/v3/api-docs`.

## Dostęp

Odczyt katalogu jest publiczny. Role `EMPLOYEE` i `ADMIN` zarządzają filmami i kategoriami. Wyłącznie `CUSTOMER` korzysta z prywatnej listy. Identyfikator konta pochodzi z sesji.

Przy zapisie zachowaj cookie `JSESSIONID` i dodaj nagłówek `X-CSRF-TOKEN`. Pobierz token przez `GET /api/auth/csrf` przed logowaniem i ponownie po zalogowaniu. [Logowanie i sesja](API_M1.md)

| Żądanie | Metoda kontrolera | Wynik |
|---|---|---|
| `GET /api/movies` | `MovieController.list` | 200, strona filmów |
| `GET /api/movies/{id}` | `MovieController.find` | 200, film z kategoriami |
| `POST /api/movies` | `MovieController.create` | 201, nowy film |
| `PUT /api/movies/{id}` | `MovieController.update` | 200, film po edycji |
| `DELETE /api/movies/{id}` | `MovieController.delete` | 204, usunięto film |
| `GET /api/categories` | `CategoryController.list` | 200, strona kategorii |
| `GET /api/categories/{id}` | `CategoryController.find` | 200, kategoria |
| `POST /api/categories` | `CategoryController.create` | 201, nowa kategoria |
| `PUT /api/categories/{id}` | `CategoryController.update` | 200, kategoria po zmianie nazwy |
| `DELETE /api/categories/{id}` | `CategoryController.delete` | 204, usunięto kategorię i jej powiązania z filmami |
| `GET /api/users/me/selected-movies` | `SelectedMovieController.listOwn` | 200, tablica filmów klienta |
| `PUT /api/users/me/selected-movies/{movieId}` | `SelectedMovieController.select` | 204, film jest na liście |
| `DELETE /api/users/me/selected-movies/{movieId}` | `SelectedMovieController.remove` | 204, filmu nie ma na liście |

## Przykład demonstracji

1. Jako pracownik wykonaj dwa żądania `POST /api/categories` z treścią `{"name":"Dramat"}` i `{"name":"Przygoda"}`. Zapisz identyfikatory z odpowiedzi. Nazwy są unikalne bez rozróżniania wielkości liter.
2. Wyślij `POST /api/movies` z typem `application/json`. Wstaw identyfikatory utworzonych kategorii zamiast przykładowych 1 i 2.

```json
{
  "title": "Nocny pociąg",
  "description": "Podróż przez góry",
  "durationMinutes": 120,
  "categoryIds": [1, 2]
}
```

Odpowiedź `201` zawiera identyfikator filmu i listę kategorii.

```json
{
  "id": 7,
  "title": "Nocny pociąg",
  "description": "Podróż przez góry",
  "durationMinutes": 120,
  "categories": [
    {"id": 1, "name": "Dramat"},
    {"id": 2, "name": "Przygoda"}
  ]
}
```

3. Wywołaj `GET /api/movies?title=NOCNY&categoryId=1&minDuration=90&maxDuration=120&page=0&size=10`. Filtry są opcjonalne i łączone przez AND. Tytuł dopasowuje fragment bez rozróżniania wielkości liter. Granice czasu trwania są włączne. Wyniki znajdują się w `content`, a liczba trafień w `totalElements`.
4. Zaloguj się jako klient. Wywołaj `PUT /api/users/me/selected-movies/7` bez treści, używając rzeczywistego ID filmu. Powtórz żądanie. Oba zwracają `204`, a lista zawiera jeden wpis. Po ponownym logowaniu sprawdź `GET /api/users/me/selected-movies`.
5. Powtórz wybór z drugiego konta klienta. Powstaną dwa niezależne wpisy dla jednego filmu. Usunięcie wyboru przez pierwszego klienta pozostawia wpis drugiego.

## Walidacja i błędy

- `MovieRequest` wymaga niepustego tytułu, dodatniego czasu w minutach i zbioru dodatnich ID kategorii. Opis jest opcjonalny. `PUT` zastępuje dane filmu i cały zbiór kategorii. Pusta tablica `[]` usuwa przypisania.
- `CategoryRequest` wymaga niepustej nazwy. Tytuł i nazwę przycinamy przed zapisem. Identyfikatory zasobów są dodatnie.
- `page` liczymy od 0. `size` przyjmuje wartości 1–100, domyślnie 20. Filmy są sortowane po tytule i ID, kategorie po nazwie i ID.
- `400` oznacza niepoprawne dane, w tym odwrócone granice czasu. `401` oznacza brak sesji, `403` brak uprawnień lub błędny token CSRF. `404` oznacza brak filmu lub kategorii.
- `409` występuje przy powtórzeniu nazwy kategorii, próbie usunięcia filmu powiązanego z seansem lub dodaniu 21. filmu. Powtórny wybór istniejącego wpisu działa także przy pełnej liście.

## Implementacja i weryfikacja

`MovieService` i `CategoryService` obsługują zapis oraz mapowanie na DTO w transakcji. `MovieSpecifications.matching` buduje warunki zapytania. Po pobraniu strony `MovieRepository.findWithCategoriesByIds` wczytuje kategorie jednym zapytaniem dla jej filmów.

`SelectedMovieService.select` blokuje wiersz użytkownika przez `UserRepository.findLockedById`, sprawdza istniejący wpis i liczy wybory przed zapisem. `remove` używa tej samej blokady. Migracja [V2](../src/main/resources/db/migration/V2__user_selected_movies.sql) zapewnia unikalność pary użytkownik–film i automatyczne usuwanie powiązań przy usunięciu konta lub filmu.

Testy modułu, schematu i dokumentacji na PostgreSQL przez Testcontainers wymagają działającego Dockera.

```powershell
.\gradlew.bat test --tests 'pl.realmadryt.cinema.movie.*' --tests '*SchemaMigrationIntegrationTest' --tests '*OpenApiDocsIntegrationTest'
```

`MovieHttpIntegrationTest` sprawdza pełny przepływ HTTP. `SelectedMovieIntegrationTest` uruchamia dwa równoczesne wybory przy 19 wpisach. Oczekiwany wynik to jeden sukces, jeden konflikt i dokładnie 20 zapisanych filmów.

### Wynik weryfikacji modułu

Kompilacja `testClasses` zakończyła się powodzeniem. W lokalnym przebiegu JUnit na PostgreSQL 18.2 przeszło 78 z 78 testów projektu. Flyway zastosował V1 i V2 na pustej bazie. Na czas tego przebiegu w kopiach klas testowych zastąpiono uruchamianie kontenerów połączeniem z osobną lokalną bazą. W repozytorium testy integracyjne korzystają z Testcontainers i obrazu PostgreSQL 17.7.
