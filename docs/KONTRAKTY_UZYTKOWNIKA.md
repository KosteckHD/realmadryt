# Kontrakty i walidacja kont użytkowników (M1)

Dokument opisuje faktyczne DTO kont, reguły walidacji oraz miejsce, w którym każda reguła jest sprawdzana. Uzupełnia [API M1](API_M1.md) i sekcję kontraktów w [architekturze](ARCHITEKTURA.md#7-kontrakty-api). Zadania M1-05 i M1-08 z [planu](PLAN_ZESPOLU.md).

## DTO

Wszystkie DTO są rekordami w pakiecie `pl.realmadryt.cinema.user.api.dto`.

| Klasa | Pola | Użycie |
| --- | --- | --- |
| `RegisterUserRequest` | `firstName`, `lastName`, `email`, `password` | `POST /api/auth/register` (`AuthController.register` → `UserService.registerCustomer`) |
| `CreateUserRequest` | jak wyżej + `role` | `POST /api/users` (`UserController.create` → `UserService.createUser`) |
| `UpdateUserRequest` | `firstName`, `lastName`, `email` | `PUT /api/users/me` (`updateOwn`) oraz `PUT /api/users/{id}` (`update`) |
| `UserResponse` | `id`, `firstName`, `lastName`, `email`, `role`, `createdAt` | odpowiedź wszystkich endpointów kont |

Uwagi do zgodności z architekturą:

- Architektura wymienia osobny `UpdateOwnProfileRequest`. W kodzie edycję własnego profilu i edycję administracyjną obsługuje jeden `UpdateUserRequest`, bo oba mają te same pola.
- Plan wymienia klasę `UserMapper`. Mapowanie encji na odpowiedź realizuje metoda fabryczna `UserResponse.from(User)`. Osobna klasa nie jest potrzebna, dopóki mapowanie jest jednokierunkowe i jednolinijkowe.

## Reguły walidacji

| Pole | Reguła | Gdzie sprawdzana | Błąd |
| --- | --- | --- | --- |
| `firstName`, `lastName` | wymagane, nie same białe znaki, maks. 100 znaków | `@NotBlank @Size(max=100)` w DTO | `400` z listą `fields` |
| `firstName`, `lastName` | zapisywane po `trim()` | `UserService.create` / `updateOwn` | — |
| `email` | wymagany, poprawny format, maks. 254 znaki | `@NotBlank @Email @Size(max=254)` | `400` |
| `email` | trimowany i zamieniany na małe litery (`Locale.ROOT`) | `UserService.email` | — |
| `email` | unikalny | `UserService` (`existsByEmail`, `findByEmail`) oraz `UNIQUE` w bazie przy równoczesnych żądaniach | `409` |
| `password` | wymagane, min. 12 znaków | `@NotNull @Size(min=12)` | `400` |
| `password` | maks. 72 bajty UTF-8 (limit BCrypt) | `UserService.validatePassword` | `400` |
| `role` (tylko `CreateUserRequest`) | wymagana; `CUSTOMER` lub `EMPLOYEE` | `@NotNull`; `ADMIN` odrzuca `UserService.createUser` | `400` |
| nieznane pola JSON | odrzucane, np. `role` w rejestracji | `spring.jackson.deserialization.fail-on-unknown-properties: true` | `400` |

Limit 100 znaków imienia i nazwiska jest liczony przed `trim()`. Architektura opisuje go jako długość „po trimowaniu”. Różnica dotyczy tylko nazw z dodatkowymi spacjami na brzegach, ale warto ją ujednolicić w zespole.

Hasło nigdy nie trafia do odpowiedzi: `UserResponse` nie ma pola hasła ani hasha, a hash jest tworzony przez `PasswordEncoder` (BCrypt przez `DelegatingPasswordEncoder`).

Rola jest ustalana po stronie serwera: rejestracja publiczna zawsze tworzy `CUSTOMER`, a `UpdateUserRequest` nie ma pola `role`, więc edycja nie może jej zmienić.

## Format błędów

`ApiErrors` zwraca `ProblemDetail` (`application/problem+json`). Błędy walidacji DTO mają `detail` „Niepoprawne dane wejściowe.” i właściwość `fields` z listą `pole: komunikat`. Niepoprawny JSON lub nieznane pole daje „Niepoprawny format żądania lub nieznane pole.”. Wyjątki domenowe `ApiException` mają własny status i komunikat.

## Testy

- `UserDtoValidationTest`: reguły adnotacji każdego DTO, granice długości (100 imię/nazwisko, 254 e-mail, 12 hasło), brak pola `role` w rejestracji i edycji, brak hasła w `UserResponse`. Nie wymaga Dockera.
- `UserServiceRulesTest`: limit 72 bajtów UTF-8, trimowanie imion, zakaz tworzenia drugiego administratora, normalizacja e-maila przy edycji, konflikt e-maila, `404` dla brakującego konta, zakaz usunięcia własnego konta administratora. Nie wymaga Dockera.
- `UserServiceTest` (istniejący): rejestracja z hashowaniem i normalizacją, duplikat e-maila.
- `AuthHttpIntegrationTest` (istniejący, PostgreSQL w Testcontainers): te same reguły sprawdzane przez HTTP, w tym nieznane pole `role` i równoczesna rejestracja.
