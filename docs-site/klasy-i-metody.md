# Klasy i metody

Zestawienie, **która klasa i metoda realizuje którą funkcjonalność M1**.

## Uwierzytelnianie i rejestracja

### `security/AuthController`

| Metoda | Odpowiedzialność |
| --- | --- |
| `csrf(CsrfToken)` | zwraca token CSRF (`GET /api/auth/csrf`) |
| `register(RegisterUserRequest)` | publiczna rejestracja klienta (`POST /api/auth/register`), deleguje do `UserService.registerCustomer` |

Logowanie i wylogowanie obsługuje łańcuch filtrów skonfigurowany w `SecurityConfig`.

### `security/SecurityConfig`

| Metoda | Odpowiedzialność |
| --- | --- |
| `filterChain(HttpSecurity, UserRepository)` | reguły autoryzacji ścieżek, konfiguracja logowania/wylogowania, CSRF, obsługa `401`/`403`, rejestracja `ActiveUserFilter` |
| `passwordEncoder()` | `DelegatingPasswordEncoder` (BCrypt) |
| `userDetailsService(UserRepository)` | ładowanie konta po znormalizowanym e-mailu |

### `security/CinemaPrincipal` i `security/ActiveUserFilter`

- `CinemaPrincipal` — tożsamość zalogowanego konta (identyfikator), bez hasła.
- `ActiveUserFilter` — przy każdym żądaniu weryfikuje, że konto nadal istnieje;
  blokuje dostęp po usunięciu konta.

## Konta użytkowników

### `user/api/UserController`

Mapowanie HTTP na metody serwisu. Identyfikator zalogowanego użytkownika pobierany jest
z sesji (`@AuthenticationPrincipal CinemaPrincipal`), nie z treści żądania.

| Endpoint | Metoda kontrolera | Metoda serwisu |
| --- | --- | --- |
| `GET /api/users/me` | `me(principal)` | `own(id)` |
| `PUT /api/users/me` | `me(principal, body)` | `updateOwn(id, body)` |
| `POST /api/users` | `create(body)` | `createUser(body)` |
| `GET /api/users` | `list(pageable)` | `list(pageable)` |
| `GET /api/users/{id}` | `get(id)` | `find(id)` |
| `PUT /api/users/{id}` | `update(id, body)` | `update(id, body)` |
| `DELETE /api/users/{id}` | `delete(id, principal)` | `delete(id, actorId)` |

### `user/UserService`

Reguły biznesowe i uprawnienia. Metody administracyjne chroni `@PreAuthorize("hasRole('ADMIN')")`.

| Metoda | Działanie |
| --- | --- |
| `registerCustomer(RegisterUserRequest)` | tworzy konto z rolą `CUSTOMER` |
| `createUser(CreateUserRequest)` | ADMIN; tworzy `CUSTOMER`/`EMPLOYEE` (blokuje tworzenie kolejnego `ADMIN`) |
| `own(Long id)` | odczyt własnego konta |
| `find(Long id)` | ADMIN; odczyt dowolnego konta |
| `list(Pageable)` | ADMIN; stronicowana lista kont |
| `updateOwn(Long id, UpdateUserRequest)` | edycja danych kontaktowych; kontrola unikalności e-maila |
| `update(Long id, UpdateUserRequest)` | ADMIN; edycja dowolnego konta |
| `delete(Long id, Long actor)` | ADMIN; usunięcie konta, z blokadą usunięcia samego siebie |

Prywatne metody pomocnicze: `email(...)` (normalizacja), `validatePassword(...)`
(limit 72 bajtów UTF-8), `create(...)` (wspólna logika tworzenia z kontrolą zajętości e-maila).

### `user/User` (encja)

- konstruktor pilnujący niezmienników (niepuste dane, rola),
- `changeContactDetails(firstName, lastName, email)` — zmiana danych kontaktowych.

### DTO — `user/api/dto`

`RegisterUserRequest`, `CreateUserRequest`, `UpdateUserRequest`, `UserResponse`
(`UserResponse.from(User)` mapuje encję na odpowiedź bez hasła).

## Obsługa błędów

### `common/ApiErrors` i `common/ApiException`

- `ApiException` — wyjątek domenowy niosący status HTTP i komunikat.
- `ApiErrors` — mapuje błędy walidacji, konflikty ograniczeń bazy i `ApiException`
  na wspólny `ProblemDetail` (JSON).

## Konfiguracja startowa

### `config/LocalAdminBootstrap`

Tworzy startowe konto administratora w profilu lokalnym na podstawie zmiennych
środowiskowych (`ADMIN_EMAIL`, `ADMIN_PASSWORD`) — bez stałego hasła w repozytorium.

## Rdzeń rezerwacji (wewnętrzny) <Badge type="tip" text="rdzeń: M1 · API: M2" />

Klasy pakietu `reservation/` tworzą transakcyjny fundament rezerwacji opisany na
stronie [Rdzeń rezerwacji](/rezerwacje). Publiczny kontroler REST powstanie w M2.
