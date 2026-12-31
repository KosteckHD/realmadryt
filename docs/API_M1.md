# API i demonstracja M1

Dokument dotyczy obecnej implementacji. Ścieżki są względne wobec `http://localhost:8080`. Konto klienta rejestruje się publicznie; konta pracownika zakłada administrator. Użytkownik i pracownik nie mają dostępu do administracyjnego CRUD.

## Sesja i CSRF

Najpierw `GET /api/auth/csrf`; odpowiedź zawiera `token`, `headerName` i `parameterName`. Należy zachować cookie sesji i podać token w nagłówku wskazanym przez `headerName` przy wszystkich metodach zmieniających stan, włącznie z rejestracją i logowaniem. Po logowaniu i wylogowaniu należy pobrać nowy token. Logowanie używa danych formularza, nie JSON.

| Metoda | Endpoint | Dostęp | Wynik |
| --- | --- | --- | --- |
| GET | `/api/auth/csrf` | publiczny | `200`, token CSRF |
| POST | `/api/auth/register` | publiczny + CSRF | `201`, konto `CUSTOMER` |
| POST | `/api/auth/login` | publiczny + CSRF | `204` i sesja; błędne dane `401` |
| POST | `/api/auth/logout` | zalogowany + CSRF | `204`, koniec sesji |
| GET | `/api/users/me` | zalogowany | `200`, własne konto |
| PUT | `/api/users/me` | zalogowany + CSRF | `200`, zmienione własne dane |
| POST | `/api/users` | ADMIN + CSRF | `201`, konto CUSTOMER lub EMPLOYEE |
| GET | `/api/users?page=0&size=20` | ADMIN | `200`, strona kont |
| GET | `/api/users/{id}` | ADMIN | `200` lub `404` |
| PUT | `/api/users/{id}` | ADMIN + CSRF | `200`, zmienione dane |
| DELETE | `/api/users/{id}` | ADMIN + CSRF | `204`, `404` lub `409` |

Odpowiedź użytkownika zawiera `id`, `firstName`, `lastName`, `email`, `role`, `createdAt`; nie zawiera hasła ani jego hasha. Brak uwierzytelnienia daje `401`, brak uprawnień lub tokena CSRF daje `403`. Niewłaściwe dane dają `400`, konflikt adresu e-mail lub ograniczeń bazy `409`. Administrator nie może usunąć własnego konta; użytkownika z historią rezerwacji chroni klucz obcy.

Rejestracja przyjmuje `firstName`, `lastName`, `email`, `password`. Administracyjne tworzenie przyjmuje dodatkowo `role` (`CUSTOMER` albo `EMPLOYEE`). Edycja przyjmuje `firstName`, `lastName`, `email`. Nieznane pola JSON są odrzucane. Hasło musi mieć co najmniej 12 znaków i nie więcej niż 72 bajty UTF-8. Adres e-mail jest normalizowany do małych liter.

## Scenariusz demonstracji w PowerShell

Po uruchomieniu bazy i aplikacji zgodnie z README, przykład używa osobnej sesji HTTP i danych przykładowych:

```powershell
$base = 'http://localhost:8080'
$csrf = Invoke-RestMethod "$base/api/auth/csrf" -SessionVariable cinemaSession
$headers = @{ $csrf.headerName = $csrf.token }
$registration = @{
    firstName = 'Anna'; lastName = 'Nowak'; email = 'anna@example.test'
    password = 'przykladowe-haslo-123'
} | ConvertTo-Json
Invoke-RestMethod "$base/api/auth/register" -Method Post -WebSession $cinemaSession -Headers $headers -ContentType 'application/json' -Body $registration
Invoke-WebRequest "$base/api/auth/login" -Method Post -WebSession $cinemaSession -Headers $headers -ContentType 'application/x-www-form-urlencoded' -Body @{ email = 'anna@example.test'; password = 'przykladowe-haslo-123' }
$csrf = Invoke-RestMethod "$base/api/auth/csrf" -WebSession $cinemaSession
$headers = @{ $csrf.headerName = $csrf.token }
Invoke-RestMethod "$base/api/users/me" -WebSession $cinemaSession
Invoke-WebRequest "$base/api/auth/logout" -Method Post -WebSession $cinemaSession -Headers $headers
```

Przy powtórzeniu demonstracji należy użyć innego adresu e-mail albo usunąć konto przez administratora. Aby zademonstrować uprawnienia, zaloguj się osobną sesją jako administrator z lokalnych zmiennych środowiskowych, a następnie utwórz pracownika przez `POST /api/users`; pokaż, że pracownik nie może wywołać `GET /api/users`.

## Klasy i odpowiedzialność

- `AuthController.csrf` i `register`: token CSRF oraz publiczna rejestracja. Logowaniem i wylogowaniem zajmuje się łańcuch skonfigurowany w `SecurityConfig.filterChain`.
- `UserController`: własny profil i administracyjne endpointy kont. `UserService.registerCustomer`, `createUser`, `find`, `list`, `updateOwn`, `update`, `delete` realizują odpowiednie operacje; hasła koduje `PasswordEncoder`.
- `CinemaPrincipal` przechowuje identyfikator konta i usuwa hash po uwierzytelnieniu. `ActiveUserFilter` sprawdza istnienie konta przy kolejnych żądaniach.
- `ApiErrors` mapuje błędy walidacji, konflikty bazy i wyjątki domenowe. `V1__cinema_schema.sql` oraz klasy encji opisują model całego systemu.
- `ReservationService` jest wewnętrznym fundamentem kolejnego etapu; nie udostępniono jeszcze publicznych endpointów rezerwacji. Sposób synchronizacji opisano w [architekturze](ARCHITEKTURA.md).

Testy `AuthHttpIntegrationTest` sprawdzają publiczną rejestrację, logowanie, CSRF, odmowę dostępu, CRUD administratora i utratę dostępu po usunięciu konta. `ReservationConcurrencyIntegrationTest` sprawdza trzy przypadki równoległych operacji w PostgreSQL. Oba zestawy wymagają działającego Dockera.
