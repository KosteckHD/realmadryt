# Bezpieczeństwo

Uwierzytelnianie i autoryzacja oparte na **Spring Security**. Konfiguracja znajduje się
w `SecurityConfig.filterChain`.

## Uwierzytelnianie

- **Sesja + cookie `HttpOnly`** — standardowy mechanizm Spring Security, bez własnego
  protokołu tokenów.
- **Logowanie**: `POST /api/auth/login` przyjmuje dane formularza
  (`application/x-www-form-urlencoded`) z polami `email` i `password`. Rejestracja i CRUD
  używają JSON. Handler sukcesu zwraca `204`, a błędu `401` (JSON), bez przekierowania.
- **Hasła**: `DelegatingPasswordEncoder` z BCrypt. Hash nigdy nie trafia do DTO ani logów.
- **`CinemaPrincipal`** przechowuje identyfikator konta i usuwa hash po uwierzytelnieniu.
- **`ActiveUserFilter`** sprawdza istnienie konta przy każdym żądaniu — po usunięciu konta
  dostęp z istniejącej sesji jest natychmiast blokowany.

## Ochrona CSRF

CSRF jest **włączone** dla operacji zmieniających stan. Klient:

1. pobiera token z `GET /api/auth/csrf` (odpowiedź zawiera `token`, `headerName`,
   `parameterName`) i zachowuje cookie sesji,
2. dodaje token w nagłówku wskazanym przez `headerName` (domyślnie `X-CSRF-TOKEN`)
   przy każdej operacji zapisującej — w tym rejestracji, logowaniu i wylogowaniu,
3. po logowaniu i wylogowaniu pobiera **nowy** token.

Brak poprawnego tokena CSRF przy operacji zapisu skutkuje odpowiedzią `403`.

## Przebieg uwierzytelnienia

```mermaid
sequenceDiagram
  participant K as Klient
  participant A as AuthController / SecurityConfig
  participant U as UserService
  participant DB as PostgreSQL
  K->>A: GET /api/auth/csrf
  A-->>K: 200 token CSRF + cookie sesji
  K->>A: POST /api/auth/register (JSON + CSRF)
  A->>U: registerCustomer(...)
  U->>DB: zapis konta (rola CUSTOMER, hasło BCrypt)
  A-->>K: 201 UserResponse (bez hasła)
  K->>A: POST /api/auth/login (form + CSRF)
  A-->>K: 204 + sesja
  K->>A: GET /api/users/me
  A-->>K: 200 własne konto
```

## Autoryzacja — role i uprawnienia

Dostęp sterowany w `SecurityConfig` oraz adnotacjami `@PreAuthorize` w serwisie.

| Operacja | Anonimowy | CUSTOMER | EMPLOYEE | ADMIN |
| --- | :---: | :---: | :---: | :---: |
| CSRF, rejestracja klienta, logowanie | ✅ | ✅ | ✅ | ✅ |
| Odczyt/edycja własnego profilu, wylogowanie | ❌ | ✅ | ✅ | ✅ |
| Lista, tworzenie, odczyt, edycja, usunięcie dowolnego konta | ❌ | ❌ | ❌ | ✅ |

::: tip Zasady odpowiedzi
Brak ważnej sesji → **401**. Niewłaściwa rola lub brak tokena CSRF przy zapisie → **403**.
Kontrola ról dotyczy także metod serwisu (`@PreAuthorize("hasRole('ADMIN')")`),
nie tylko warstwy HTTP.
:::

## Reguły kont

- Publiczna rejestracja zawsze tworzy konto z rolą `CUSTOMER` — DTO rejestracji **nie ma**
  pola `role`. Rolę ustawia serwer.
- Konto `EMPLOYEE` tworzy administrator przez `POST /api/users`.
- Konto startowego administratora powstaje wyłącznie z lokalnej konfiguracji/zmiennych
  środowiskowych (`LocalAdminBootstrap`) — bez stałego hasła w repozytorium.
- Administrator nie może usunąć własnego konta.
- Nieznane pola JSON w żądaniach (np. `role` w rejestracji) są odrzucane kodem `400`.
