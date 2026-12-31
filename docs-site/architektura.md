# Architektura

## Założenia

- Jeden proces aplikacji i jedna baza danych.
- Podział na **pakiety według obszarów domenowych**.
- Spójny przepływ warstw: **Controller → Service → Repository**.
- Encje **nie są** zwracane bezpośrednio przez REST — API używa DTO.
- Reguły pojedynczego obiektu pilnują metody domenowe w encjach; uprawnienia zależne
  od danych, transakcje i reguły obejmujące wiele obiektów realizują serwisy.
- Role modelowane przez `enum` i kompozycję — bez dziedziczenia typu
  (`Customer extends User`).

## Przepływ warstw

```mermaid
flowchart LR
  Client[Klient HTTP] --> C[Controller<br/>REST, DTO]
  C --> S[Service<br/>reguły, transakcje, uprawnienia]
  S --> R[Repository<br/>Spring Data JPA]
  R --> DB[(PostgreSQL)]
  S -. publikuje .-> E[Zdarzenia aplikacji]
```

## Struktura pakietów

```text
pl.realmadryt.cinema
├── CinemaApplication.java      uruchomienie aplikacji
├── config/                     konfiguracja, domyślne konto administratora
│   └── LocalAdminBootstrap.java
├── common/                     wspólne błędy i obsługa wyjątków
│   ├── ApiErrors.java
│   └── ApiException.java
├── security/                   uwierzytelnianie, sesja, uprawnienia
│   ├── AuthController.java
│   ├── SecurityConfig.java
│   ├── CinemaPrincipal.java
│   └── ActiveUserFilter.java
├── user/                       konta użytkowników
│   ├── User.java  Role.java  UserRepository.java  UserService.java
│   └── api/
│       ├── UserController.java
│       └── dto/  RegisterUserRequest  CreateUserRequest  UpdateUserRequest  UserResponse
├── movie/                      model: Movie, Category          (CRUD → M2)
├── room/                       model: Room                      (zarządzanie → M2)
├── screening/                  model: Screening + repozytorium  (repertuar → M2)
└── reservation/                encja + transakcyjny rdzeń rezerwacji
    ├── Reservation.java  ReservationStatus.java  ReservationView.java
    ├── ReservationRepository.java  ReservationService.java
    └── ReservationCreatedEvent.java  ReservationCancelledEvent.java
```

::: info Zakres M1
Pakiety `movie/`, `room/` i `screening/` zawierają już **model** (encje i tabele),
zgodnie z wymaganiami M1. Publiczne operacje na tych obszarach
(CRUD filmów, zarządzanie salami i repertuarem) powstaną w **M2**.
:::

## Obsługa błędów

Wspólny format błędów oparty na `ProblemDetail` (pola `status`, `title`, `detail`).
Klasa `ApiErrors` mapuje błędy walidacji, konflikty ograniczeń bazy i wyjątki domenowe
(`ApiException`) na spójne odpowiedzi JSON. Błędy nie ujawniają haseł, hashy ani
stosu wyjątków. Szczegóły: [Klasy i metody](/klasy-i-metody).
