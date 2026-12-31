# Proponowana architektura i kontrakty

Dokument opisuje model i architekturę docelową. Działające operacje opisują [API kont](API_M1.md) i [API filmów](API_FILMY.md). Zakres kolejnych prac zawiera [plan M2](PLAN_PRACY_4_OSOBY.md).

## 1. Stos i organizacja

Obowiązkowe według PDF: Java, Gradle, Spring Boot. Proponujemy Java 21, Spring MVC, Spring Data JPA, Spring Security, Bean Validation, PostgreSQL, Flyway, JUnit i testy integracyjne PostgreSQL przez Testcontainers. Lokalna baza w Docker Compose; do M3 lokalny odbiornik SMTP, np. Mailpit. Frontend opcjonalny.

Projekt używa Spring Boot 4.2.0, Java 21, Gradle Wrapper 9.1.0 i PostgreSQL 17.7. Wersje bibliotek zarządzanych przez Spring Boot przyjmujemy z jego zarządzania zależnościami. Źródło: [Spring Boot System Requirements](https://docs.spring.io/spring-boot/system-requirements.html).

Jeden proces aplikacji i jedna baza. Pakiety według obszarów, ze spójnym przepływem `Controller -> Service -> Repository`:

```text
pl.realmadryt.cinema
  config/           konfiguracja aplikacji, startowe konto administratora
  common/           wspólne błędy i obsługa wyjątków
  security/         uwierzytelnianie, sesja, uprawnienia
  user/             User, Role, serwis kont, repozytorium
    api/            kontroler, mapper i dto/
  movie/            Movie, Category, katalog i wyszukiwanie
  room/             Room i obsługa sal
  screening/        Screening i repertuar
  reservation/      Reservation i transakcyjny rdzeń rezerwacji
    api/            kontroler i DTO rezerwacji
  recommendation/   rekomendacje
  statistics/       zapytania agregujące
  notification/     e-mail i obsługa zdarzeń
```

Metody domenowe pilnują prostych reguł obiektu. Serwisy odpowiadają za uprawnienia zależne od danych, transakcje i reguły dotyczące kilku obiektów. Encje nie są zwracane bezpośrednio przez REST; API używa DTO. Relacje JPA domyślnie leniwe, dane do odpowiedzi pobierane świadomie. Kod modeluje role przez enum i kompozycję, bez sztucznego dziedziczenia `Customer extends User`.

## 2. Założenia domenowe

- Jedno kino jest kontekstem całej aplikacji; nie wymaga tabeli sieci kin.
- Jedno konto ma jedną rolę: `CUSTOMER`, `EMPLOYEE` albo `ADMIN`. Pracownik ma imię, nazwisko, poprawny unikalny e-mail i możliwość logowania.
- Rezerwacja dotyczy jednego seansu i dodatniej liczby biletów. W wersji podstawowej bilety są reprezentowane przez `ticketCount`; nie ma przydziału miejsc ani osobnego obiegu biletu.
- Limit x oznacza łączną liczbę aktywnych biletów użytkownika na dany seans, także z kilku rezerwacji. Konfiguracja `cinema.max-tickets-per-user-per-screening` ma być dodatnia i obowiązywać w każdym profilu. Wartość uzgadnia zespół z prowadzącą; konfiguracja testowa może mieć własną wartość.
- Rezerwacja jest od razu potwierdzona (`CONFIRMED`) albo anulowana (`CANCELLED`). Brak płatności i tymczasowego blokowania miejsc.
- Rezerwowanie i anulowanie przez klienta jest możliwe tylko przed rozpoczęciem seansu.
- Czas przechowujemy jako chwilę ze strefą/offsetem, w bazie `timestamptz`. API wymaga ISO 8601 z offsetem; prezentacja lokalna w `Europe/Warsaw`.
- Pojemność sali jest niezmienna po przypisaniu pierwszego seansu. To upraszcza kontrolę dostępności; zmiany sal bez seansów są dozwolone.

Limit x i brak numeracji miejsc są założeniami do potwierdzenia, a nie rozstrzygnięciami narzuconymi przez PDF.

## 3. Model obiektowy

```mermaid
classDiagram
  class User {
    Long id
    String firstName
    String lastName
    String email
    String passwordHash
    Role role
    Instant createdAt
    changeContactDetails()
  }
  class Role {
    <<enumeration>>
    CUSTOMER
    EMPLOYEE
    ADMIN
  }
  class Movie {
    Long id
    String title
    String description
    int durationMinutes
    Set~Category~ categories
    updateDetails()
    assignCategories()
  }
  class Category {
    Long id
    String name
    rename()
  }
  class SelectedMovie {
    SelectedMovieId id
  }
  class SelectedMovieId {
    Long userId
    Long movieId
  }
  class Room {
    Long id
    String name
    int capacity
  }
  class Screening {
    Long id
    Instant startsAt
    Instant endsAt
  }
  class Reservation {
    Long id
    int ticketCount
    ReservationStatus status
    Instant createdAt
    Instant cancelledAt
    cancel(Instant now)
  }
  class ReservationStatus {
    <<enumeration>>
    CONFIRMED
    CANCELLED
  }
  User --> Role
  SelectedMovie *-- SelectedMovieId
  Movie "0..*" -- "0..*" Category
  Movie "1" <-- "0..*" Screening
  Room "1" <-- "0..*" Screening
  User "1" <-- "0..*" Reservation
  Screening "1" <-- "0..*" Reservation
  Reservation --> ReservationStatus
```

Powyższe klasy to model utrwalany. Statystyki i rekomendacje zaplanowano jako wyniki obliczeń z tego modelu. Planowany `EmailNotificationService` ma obsługiwać zdarzenia `ReservationCreatedEvent` i `ReservationCancelledEvent`, już publikowane przez serwis rezerwacji. Przyszłe usługi nie wymagają dodatkowych encji w wersji podstawowej.

## 4. Model bazodanowy

```mermaid
erDiagram
  USERS ||--o{ RESERVATIONS : creates
  USERS ||--o{ USER_SELECTED_MOVIES : selects
  MOVIES ||--o{ USER_SELECTED_MOVIES : selected
  MOVIES ||--o{ SCREENINGS : shown_as
  ROOMS ||--o{ SCREENINGS : hosts
  SCREENINGS ||--o{ RESERVATIONS : has
  MOVIES ||--o{ MOVIE_CATEGORIES : categorized
  CATEGORIES ||--o{ MOVIE_CATEGORIES : contains

  USERS {
    bigint id PK
    text first_name
    text last_name
    text email UK
    text password_hash
    text role
    timestamptz created_at
  }
  MOVIES {
    bigint id PK
    text title
    text description
    integer duration_minutes
  }
  CATEGORIES {
    bigint id PK
    text name
  }
  MOVIE_CATEGORIES {
    bigint movie_id PK,FK
    bigint category_id PK,FK
  }
  USER_SELECTED_MOVIES {
    bigint user_id PK,FK
    bigint movie_id PK,FK
  }
  ROOMS {
    bigint id PK
    text name UK
    integer capacity
  }
  SCREENINGS {
    bigint id PK
    bigint movie_id FK
    bigint room_id FK
    timestamptz starts_at
    timestamptz ends_at
  }
  RESERVATIONS {
    bigint id PK
    bigint user_id FK
    bigint screening_id FK
    integer ticket_count
    text status
    timestamptz created_at
    timestamptz cancelled_at
  }
```

Tabela połączeniowa nie wymaga oddzielnej klasy `MovieCategory`, dopóki przypisanie nie ma własnych dodatkowych atrybutów. Unikalność nazw kategorii zapewnia indeks wyrażenia `lower(name)`, dlatego nie oznaczono kolumny `name` jako osobnego klucza unikalnego.

Migracja V2 dodaje `user_selected_movies`. Klucz złożony zabezpiecza przed powtórzeniem wyboru. Indeks po `movie_id` wspiera zliczanie zainteresowanych klientów. Limit 20 wyborów egzekwuje `SelectedMovieService` w transakcji z blokadą użytkownika.

Reguły migracji V1

1. Klucze główne tabel encji: `bigint generated ... as identity`, mapowane na `Long`; tabela połączeniowa ma złożony klucz główny.
2. Obowiązkowe pola mają `NOT NULL`; opis filmu może być pusty. `cancelled_at` jest puste dla `CONFIRMED`, obowiązkowe dla `CANCELLED`.
3. E-mail jest trimowany i normalizowany do małych liter przez serwis. Baza wymusza unikalność i zgodność zapisanego e-maila z tą normalizacją. Wyścig rejestracji kończy się kontrolowanym `409`, nie wyłącznie sprawdzeniem `existsByEmail`.
4. `CHECK`: `capacity > 0`, `duration_minutes > 0`, `ticket_count > 0`, `ends_at > starts_at`; role i statusy ograniczone do uzgodnionych wartości. Nazwy i imiona nie mogą składać się wyłącznie ze spacji (`trim()` w PostgreSQL usuwa tylko spacje; pozostałe białe znaki odrzuca `@NotBlank` w DTO, zob. [weryfikacja modelu](MODEL_I_BAZA.md#4-uwagi-do-decyzji-zespołu)). Kategorie porównujemy bez różnicy wielkości liter przez unikalny indeks na `lower(name)`.
5. Indeksy: `screenings(movie_id)`, `screenings(room_id, starts_at)`, `reservations(user_id, screening_id, status)`, `reservations(screening_id, status)`, `movie_categories(category_id)`. Klucz `(movie_id, category_id)` indeksuje pierwszy kierunek relacji.
6. Klucze obce blokują usunięcie filmu/sali z seansami, seansu z rezerwacjami i użytkownika z historią. Usunięcie filmu/kategorii usuwa tylko wpisy powiązania kategorii, nie inne encje. `CascadeType.REMOVE` nie może usuwać współdzielonych kategorii.
7. Flyway tworzy schemat, Hibernate jedynie sprawdza jego zgodność (`ddl-auto=validate`). Testy używają tego samego typu bazy co aplikacja.

Limit x, suma biletów, brak nakładających się seansów i reguły czasu wymagają logiki transakcyjnej; prosty `CHECK` pojedynczego wiersza nie wystarcza do ich zapewnienia.

## 5. Reguły transakcyjne na M2

### Rezerwacja: reguły transakcyjne

`ReservationService.createForUser(userId, screeningId, ticketCount)` wykonuje w jednej transakcji:

1. Sprawdza dodatnią liczbę biletów i istnienie użytkownika; identyfikator pochodzi z zalogowanej sesji, nie z publicznego DTO.
2. Pobiera wiersz seansu z blokadą `PESSIMISTIC_WRITE` / `SELECT FOR UPDATE`.
3. Po uzyskaniu blokady sprawdza czas rozpoczęcia oraz sumę wszystkich potwierdzonych biletów na seans i sumę biletów tego użytkownika na seans.
4. Odrzuca żądanie, jeśli przekracza pojemność sali lub limit x.
5. Zapisuje rezerwację i publikuje zdarzenie dla powiadomień. Mail jest obsługiwany dopiero po commit.

Tworzenie i anulowanie rezerwacji oraz każda dopuszczona zmiana seansu używają tej samej blokady seansu. Agregaty odczytujemy po uzyskaniu blokady w izolacji `READ COMMITTED`. Nie utrzymujemy oddzielnego licznika wolnych miejsc: wynika z pojemności i sumy aktywnych rezerwacji. Anulowanie jest idempotentne i sprawdza właściciela; ponowne anulowanie nie zmniejsza niczego drugi raz.

Minimalne testy współbieżności: dwa żądania o ostatni bilet, równoległe próby przekroczenia x przez jednego klienta, anulowanie równoległe z rezerwacją. Warunkiem odbioru są sprawdzone sumy w bazie, nie tylko kody HTTP.

### Repertuar: właściciel - osoba 3

Seans zajmuje przedział `[startsAt, endsAt)`. Koniec jest wyliczany z długości filmu przy tworzeniu i zapisywany jako migawka; późniejsza edycja długości filmu nie przesuwa istniejących seansów. Brak dodatkowego czasu sprzątania w wersji podstawowej.

Tworzenie seansu blokuje salę i dopiero potem sprawdza nakładanie przedziałów. Wszystkie operacje wpływające na repertuar tej sali używają tej blokady, także edycja/usunięcie. Przy edycji istniejącego seansu kolejność blokad to sala -> seans; przy wielu salach rosnący identyfikator sali. Rezerwacja blokuje tylko seans. Zmiana sali istniejącego seansu oraz zmiana terminu seansu posiadającego rezerwacje są odrzucane (`409`) w wersji podstawowej. Usuwanie sali z dowolnymi seansami i zmiana jej pojemności po przypisaniu seansów również daje `409`.

Blokada sali serializuje sprawdzanie nakładania; sam test `existsOverlappingScreening()` bez blokady nie chroni dwóch równoczesnych zapisów. Zasada blokad i testy muszą trafić do dokumentacji implementacji. Mechanizm blokad: [PostgreSQL Explicit Locking](https://www.postgresql.org/docs/current/explicit-locking.html).

## 6. Konta, uprawnienia i logowanie

| Operacja | Anonimowy | CUSTOMER | EMPLOYEE | ADMIN |
| --- | --- | --- | --- | --- |
| Pobranie CSRF, rejestracja klienta, logowanie | Tak | Tak | Tak | Tak |
| Odczyt/edycja własnego profilu, wylogowanie | Nie | Tak | Tak | Tak |
| Lista, utworzenie, odczyt, edycja i usunięcie dowolnego konta | Nie | Nie | Nie | Tak |
| Odczyt katalogu i repertuaru | Tak | Tak | Tak | Tak |
| Zarządzanie filmami, kategoriami, salami, seansami | Nie | Nie | Tak | Tak |
| Tworzenie i obsługa własnych rezerwacji | Nie | Tak | Nie | Nie |
| Statystyki | Nie | Nie | Tak | Tak |
| Rekomendacje dla siebie | Nie | Tak | Nie | Nie |

To proponowana macierz ról. Brak automatycznego dziedziczenia roli klienta przez pracownika lub administratora; na demo potrzebne są odrębne konta.

Logowanie przez standardowy mechanizm Spring Security, sesję i cookie `HttpOnly`; bez własnego protokołu tokenów. `POST /api/auth/login` przyjmuje `application/x-www-form-urlencoded` (`email`, `password`), a rejestracja i CRUD używają JSON. Handlery logowania/wylogowania zwracają status JSON/204 zamiast przekierowania do strony. Hasła przez `DelegatingPasswordEncoder` z BCrypt; hash nigdy nie trafia do DTO ani logów. Źródła: [Form Login](https://docs.spring.io/spring-security/reference/servlet/authentication/passwords/form.html), [Password Storage](https://docs.spring.io/spring-security/reference/features/authentication/password-storage.html).

CSRF pozostaje włączone. Klient pobiera token z `GET /api/auth/csrf`, zachowuje cookie sesji i dodaje wskazany nagłówek do operacji zmieniających stan, w tym rejestracji, logowania i wylogowania. Po logowaniu/wylogowaniu pobiera świeży token. Przykłady HTTP muszą pokazywać całą sekwencję; testy `401`/ról dla metod zapisujących muszą zawierać poprawny CSRF, a brak tokena jest osobnym testem `403`. Źródło: [Spring Security CSRF](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html).

Publiczny DTO rejestracji i DTO edycji własnego profilu nie mają pola `role`. Rola klienta jest ustawiana po stronie serwera. Konto pracownika tworzy administrator. Konto startowego administratora powstaje wyłącznie z lokalnej konfiguracji/env; bez stałego hasła w repozytorium. Zmiana ról i reset haseł istniejących kont nie są częścią podstawowego API M1, co upraszcza unieważnianie aktywnych sesji. Usunięcie konta musi uniemożliwić dalszy dostęp także z istniejącą sesją; wymaga testu i weryfikacji istnienia konta po stronie serwera.

## 7. Kontrakty API

### M1: kontrakt do zamrożenia przed pracą równoległą

| Metoda i ścieżka | Dostęp | Sukces / główne błędy |
| --- | --- | --- |
| `GET /api/auth/csrf` | Publiczny | `200`, token i nazwa nagłówka; cookie sesji |
| `POST /api/auth/register` | Publiczny + CSRF | `201`; `400` błędne dane, `409` zajęty e-mail |
| `POST /api/auth/login` | Publiczny + CSRF | `204` i sesja; `401` błędne dane |
| `POST /api/auth/logout` | Zalogowany + CSRF | `204`, unieważniona sesja |
| `GET /api/users/me` | Zalogowany | `200`; `401` brak ważnego konta/sesji |
| `PUT /api/users/me` | Zalogowany + CSRF | `200`; `400`, `409` |
| `POST /api/users` | ADMIN + CSRF | `201`; tworzy CUSTOMER lub EMPLOYEE, `400`, `409` |
| `GET /api/users?page=0&size=20` | ADMIN | `200`, strona wyników |
| `GET /api/users/{id}` | ADMIN | `200`, `404` |
| `PUT /api/users/{id}` | ADMIN + CSRF | `200`; edycja imienia, nazwiska i e-maila, `400`, `404`, `409` |
| `DELETE /api/users/{id}` | ADMIN + CSRF | `204`; `404`, `409` przy historii rezerwacji lub próbie usunięcia siebie |

Każdy endpoint wymagający logowania zwraca `401` bez ważnej sesji i `403` dla niewłaściwej roli; brak poprawnego CSRF przy zapisie ma pierwszeństwo i również daje `403`. Kontrola ról dotyczy również serwisów udostępniających operacje administracyjne.

Wspólne pola `RegisterUserRequest`: `firstName`, `lastName`, `email`, `password`. `CreateUserRequest` dodaje rolę ograniczoną do `CUSTOMER`/`EMPLOYEE`. `UpdateUserRequest` i `UpdateOwnProfileRequest`: `firstName`, `lastName`, `email`. `UserResponse`: `id`, `firstName`, `lastName`, `email`, `role`, `createdAt`.

Walidacja startowa: imię i nazwisko po trimowaniu 1-100 znaków, e-mail poprawny i do 254 znaków, hasło co najmniej 12 znaków i nie więcej niż 72 bajty UTF-8 przy wybranym BCrypt. Komunikaty nie wymagają od użytkownika konkretnego alfabetu imienia/nazwiska. Nieznane pola JSON w żądaniach kont, np. `role` w rejestracji, są odrzucane `400`; to musi być jawnie skonfigurowane i przetestowane.

### M2 i M3: proponowane grupy endpointów

| Obszar | Kontrakt bazowy | Właściciel |
| --- | --- | --- |
| Filmy | `GET/POST /api/movies`, `GET/PUT/DELETE /api/movies/{id}`; `title`, `categoryId`, `minDuration`, `maxDuration`, `page`, `size` | Osoba 1 |
| Kategorie | `GET/POST /api/categories`, `GET/PUT/DELETE /api/categories/{id}`; `categoryIds` w DTO filmu | Osoba 1 |
| Wybór filmów | `GET /api/users/me/selected-movies`, `PUT/DELETE /api/users/me/selected-movies/{movieId}` | Osoba 1 |
| Sale | `GET/POST /api/rooms`, `GET/PUT/DELETE /api/rooms/{id}` | Osoba 2 |
| Seanse | `GET/POST /api/screenings`, `GET/PUT/DELETE /api/screenings/{id}`, `POST /api/screenings/{id}/cancel`; filtry filmu, sali, czasu i listy klienta | Osoba 3 |
| Dostępność | `GET /api/screenings/{id}/availability` | Osoba 4 |
| Rezerwacje | `POST /api/reservations`, `GET /api/reservations/me`, `GET /api/reservations/{id}`, `POST /api/reservations/{id}/cancel` | Osoba 4; integracja serwisu: zespół |
| Rekomendacje | `GET /api/recommendations/me` | Osoba 2 |
| Statystyki | `GET /api/statistics?from=...&to=...` | Osoba 4 |
| E-mail | Wewnętrzny listener zdarzeń; bez publicznego endpointu wysyłania | Osoba 4 |

`CreateReservationRequest` zawiera tylko `screeningId` i `ticketCount`. Id użytkownika pochodzi z sesji. Odczyt/anulowanie cudzej rezerwacji daje `404`; przekroczony limit, brak pojemności lub niedozwolony czas dają `409`. Listy są stronicowane, rozmiar strony ograniczony, np. do 100. Szczegóły pozostałych DTO będą dopisane przy uzgadnianiu zakresu etapów.

Wspólny format błędów: `ProblemDetail` z `status`, `title`, `detail`, `instance` i opcjonalną listą błędów pól. Filtry bezpieczeństwa również zwracają JSON. Błędy nie ujawniają haseł, hashy ani stosu wyjątków.

## 8. E-maile, rekomendacje i statystyki

E-mail wysyłany po commit transakcji do adresu zapamiętanego w zdarzeniu. Podstawowa wersja to pojedyncza próba wysyłki i czytelny log błędu bez cofania rezerwacji. Nie zapewnia trwałego ponawiania po awarii procesu; trwała kolejka/outbox jest opcjonalnym rozszerzeniem dopiero po wykonaniu wymagań. Demonstracja ma obejmować poprawną dostawę do lokalnego SMTP i kontrolowaną awarię SMTP.

Rekomendacje: najczęstsze kategorie potwierdzonych rezerwacji klienta, następnie nadchodzące filmy o wspólnych kategoriach. Przy braku historii: najpopularniejsze nadchodzące filmy według liczby potwierdzonych biletów. Rozstrzyganie remisów ustalone, np. tytuł i id, aby testy były powtarzalne. Historia oznacza również rezerwacje na seanse już zakończone.

Statystyki okresu `[from,to)` odnoszą się do czasu rozpoczęcia seansu: liczba rezerwacji, liczba potwierdzonych biletów, obłożenie seansów i ranking filmów. Każdy seans ma własny mianownik pojemności sali. Agregacja dla sali w okresie dzieli łączną liczbę biletów przez sumę pojemności wszystkich jej seansów w okresie, także pustych. Brak seansów daje brak wartości obłożenia, a nie dzielenie przez zero.
