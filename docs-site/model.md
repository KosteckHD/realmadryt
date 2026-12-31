# Model obiektowy

## Diagram klas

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
    +changeContactDetails(first, last, email)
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
  }
  class Category {
    Long id
    String name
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
    +cancel(Instant now)
  }
  class ReservationStatus {
    <<enumeration>>
    CONFIRMED
    CANCELLED
  }
  User --> Role
  Movie "0..*" -- "0..*" Category
  Movie "1" <-- "0..*" Screening
  Room "1" <-- "0..*" Screening
  User "1" <-- "0..*" Reservation
  Screening "1" <-- "0..*" Reservation
  Reservation --> ReservationStatus
```

## Encje

### User <Badge type="tip" text="M1" />

Jedno konto w systemie ma jedną rolę. \
`changeContactDetails(firstName, lastName, email)` zmienia dane kontaktowe.

| Pole | Typ | Uwagi |
| --- | --- | --- |
| id | Long | klucz główny |
| firstName / lastName | String | niepuste, 1–100 znaków |
| email | String | unikalny, znormalizowany do małych liter |
| passwordHash | String | BCrypt; nigdy nie trafia do DTO |
| role | Role | CUSTOMER / EMPLOYEE / ADMIN |
| createdAt | Instant | czas utworzenia konta |

### Role <Badge type="tip" text="M1" />

Typ wyliczeniowy `CUSTOMER`, `EMPLOYEE`, `ADMIN`. Brak dziedziczenia ról — pracownik
i administrator nie dziedziczą automatycznie uprawnień klienta.

### Movie i Category <Badge type="info" text="model: M1 · CRUD: M2" />

`Movie`: `title`, `description`, `durationMinutes` oraz zbiór kategorii.
`Category`: `name`. Relacja **wiele-do-wielu** — film może należeć do wielu kategorii
Zarządzanie filmami i kategoriami powstanie w **M2**.

### Room <Badge type="info" text="model: M1 · zarządzanie: M2" />

Sala kinowa: `name` (unikalna), `capacity` (> 0). Sale mogą mieć różną pojemność.

### Screening <Badge type="info" text="model: M1 · repertuar: M2" />

Seans: powiązany z `Movie` i `Room`, przedział czasowy `startsAt`–`endsAt`.

### Reservation i ReservationStatus <Badge type="tip" text="rdzeń: M1 · API: M2" />

`Reservation`: `ticketCount`, `status`, `createdAt`, `cancelledAt`. Konstruktor wymusza
dodatnią liczbę biletów i status początkowy `CONFIRMED`; metoda `cancel(now)` zmienia
status na `CANCELLED` i zapisuje czas anulowania (idempotentnie). `ReservationStatus`:
`CONFIRMED`, `CANCELLED`. Wewnętrzny serwis rezerwacji opisano w sekcji
[Rdzeń rezerwacji](/rezerwacje).

## Zasady odwzorowania

- Relacje JPA domyślnie **leniwe** (`FetchType.LAZY`).
- Encje mają konstruktory pilnujące niezmienników; brak publicznych setterów.
- API nie zwraca encji — mapowanie na DTO (np. `UserResponse`, `ReservationView`).
