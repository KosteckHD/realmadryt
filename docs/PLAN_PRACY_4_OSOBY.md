# Plan pracy dla czterech osób – repertuar, rezerwacje i analiza kina

Plan etapu M2 po scaleniu M1 do `main` (e213b3b). Sekcja 3 dokumentuje zrealizowany moduł katalogu. Sekcje 4–8 opisują planowane prace i kryteria odbioru. Harmonogram przedmiotu znajduje się w [planie projektu](PLAN_ZESPOLU.md).

| Osoba | Zakres | Gałąź robocza | Dokumentacja API |
|---|---|---|---|
| **1** | Filmy, kategorie, wyszukiwanie i prywatna lista do 20 filmów | `m2` | `docs/API_FILMY.md` |
| **2** | Sale, dostępność, blokady sal, wspólne reguły dostępu | `feature/rooms` | `docs/API_SALE.md` |
| **3** | Harmonogram, filtry seansów, odwoływanie seansów | `feature/screenings` | `docs/API_SEANSE.md` |
| **4** | REST rezerwacji, wolne miejsca, statystyki i raport | `feature/reservations-statistics` | `docs/API_REZERWACJE_STATYSTYKI.md` |

**Założenie dotyczące 20 filmów.** Każdy klient wybiera od 0 do 20 różnych tytułów z lokalnego katalogu. Wybór pozostaje na koncie po wylogowaniu. Planowany filtr repertuaru `selectedOnly` wykorzysta tę listę.

## 1. Jak zacząć równolegle

1. Bazą dla pozostałych modułów jest `m2` z migracją V2, katalogiem i listą filmów. Każda osoba tworzy własną gałąź z aktualnego `m2`.
2. Osoba 3 udostępnia status seansu i migrację V3. Równolegle osoba 2 przygotowuje blokadę sali, a osoba 4 obsługę rezerwacji. Po scaleniu V3 osoba 2 uzupełnia zapytanie o wolne sale, a osoba 4 obsługę odwołania. Osoba 3 może wcześniej testować harmonogram z atrapami obu serwisów.
3. Na gałęziach roboczych rozwijajcie własne pakiety. Testy serwisów mogą korzystać z atrap uzgodnionych metod. W testach integracyjnych wstawiajcie dane przez JPA lub SQL, żeby uruchomić moduł przed ukończeniem pozostałych kontrolerów.
4. Wysyłajcie mniejsze PR-y do `m2`. Najpierw połączcie zmiany statusu seansu, sal i rezerwacji, następnie harmonogram i raport. Osoba 2 przygotowuje reguły dostępu przed testami HTTP pozostałych modułów. Po każdej integracji pobierzcie zmiany z `m2` na swoje gałęzie. Końcowy PR etapu do `main` przygotowuje osoba 1.

### Zależności między modułami

| Właściciel | Wspólne elementy | Kto korzysta |
|---|---|---|
| 1 | `V2__user_selected_movies.sql`, `SelectedMovie`, `SelectedMovieRepository`, `MovieRepository` i aktualizacja `SchemaMigrationIntegrationTest` | 3 pobiera film i filtruje seanse według listy. 4 liczy zainteresowanie filmami. |
| 2 | `RoomRepository.findLockedById` i zapytanie o konflikt terminów w `RoomRepository` | 3 blokuje salę i sprawdza termin. |
| 3 | `V3__screening_status.sql`, `ScreeningStatus`, pole i metody statusu w `Screening` | 2 pomija odwołane seanse. 4 sprawdza status przy rezerwacji i w raporcie. |
| 4 | `ReservationRepository.existsByScreeningId` oraz `ReservationService.cancelForScreening` z testem | 3 sprawdza historię i anuluje rezerwacje w transakcji odwoływania seansu. |

Po wspólnym starcie **jedna osoba edytuje każdy współdzielony plik**. Osoba 1 odpowiada za `UserRepository`, testy migracji, `OpenApiConfig` i `OpenApiDocsIntegrationTest`. Osoba 2 za dalsze zmiany w `SecurityConfig` oraz testy dostępu. Osoba 3 za `Screening` i `ScreeningRepository`. Osoba 4 za `ReservationService` i `ReservationRepository`. Gdy potrzebujecie kolejnej metody, zgłoście jej sygnaturę właścicielowi.

### Kontrakty między modułami

| Metoda | Zasada użycia |
|---|---|
| `MovieRepository.findById(Long id)` → `Optional<Movie>` | 1 udostępnia repozytorium z `JpaRepository`. 3 czyta `getDurationMinutes()` w transakcji planowania seansu. |
| `SelectedMovieRepository.findMovieIdsByUserId(Long userId)` → `List<Long>` | Osoba 1 udostępniła zapytanie zwracające same identyfikatory. 3 stosuje je wyłącznie dla `selectedOnly=true`. Pusta lista oznacza zero wyników. |
| `RoomRepository.findLockedById(Long id)` → `Optional<Room>` | 2 dodaje `PESSIMISTIC_WRITE`. 3 wywołuje w transakcji przed sprawdzeniem kolizji. |
| `RoomRepository.hasOverlap(Long roomId, Instant start, Instant end, Long excludedScreeningId)` → `boolean` | 2 pisze zapytanie. 3 przekazuje `null` przy tworzeniu i ID edytowanego seansu przy zmianie terminu. |
| `ScreeningRepository.findLockedById(Long id)` → `Optional<Screening>` | **Istnieje**. 3 używa po zablokowaniu sali, 4 używa przy rezerwacji i jej anulowaniu. |
| `Screening.isCancelled()` → `boolean` | 3 dodaje metodę. 4 sprawdza ją po uzyskaniu blokady przed utworzeniem rezerwacji. |
| `ReservationRepository.existsByScreeningId(Long id)` → `boolean` | 4 dodaje metodę. 3 sprawdza wszystkie rezerwacje, także anulowane, przed edycją i usunięciem seansu. |
| `ReservationService.cancelForScreening(Long screeningId, Instant now)` → `int` | 4 implementuje. 3 wywołuje w transakcji z już zablokowanym seansem. Wynik to liczba anulowanych rezerwacji. |

## 2. Wspólne zasady implementacji

- Kod produkcyjny znajduje się w `src/main/java/pl/realmadryt/cinema`, testy w analogicznych pakietach pod `src/test/java`. W każdym module umieśćcie kontrolery w `api`, a rekordy żądań i odpowiedzi w `api.dto`.
- Korzystajcie z istniejących `ApiException`, `ApiErrors`, `CinemaPrincipal` i `@Valid`. Identyfikator zalogowanego użytkownika pobierajcie z `@AuthenticationPrincipal CinemaPrincipal principal` przez `principal.id()`.
- Własne operacje klienta wymagają roli `CUSTOMER`. Zarządzanie katalogiem, salami, seansami i raporty wymagają `EMPLOYEE` lub `ADMIN`. Publiczne odczyty opisano w tabelach. Stosujcie `@PreAuthorize` na metodach wymagających roli. Operacje wewnętrzne wywoływane przez inny serwis działają w transakcji wywołującego.
- Każdy zapis wymaga sesji i tokena CSRF. Po zalogowaniu pobierzcie nowy token z `GET /api/auth/csrf`. Opis sesji jest w [API M1](API_M1.md).
- `400` oznacza błędne dane lub filtry, `401` brak sesji, `403` niewłaściwą rolę lub błąd CSRF, `404` brak zasobu, `409` konflikt z aktualnym stanem. Cudzą rezerwację traktujcie jak brak zasobu. Odpowiedzi błędów mają format `ProblemDetail`.
- Identyfikatory mają typ `Long`. Daty w API zapisujcie w ISO 8601 z przesunięciem, np. `2027-01-15T18:00:00+01:00`. W Javie używajcie `Instant`. Przedziały czasu są lewostronnie domknięte `[from, to)`. Dla podanych obu granic wymagajcie `from < to`.
- Listy stronicowane zwracają `Page<...>`, jak w `UserController`. Przyjmują `page` od 0 i `size` od 1 do 100, domyślnie 20. Do sortowania dodajcie `id` jako rozstrzygnięcie remisu. Filtry opcjonalne łączcie przez AND.
- Odczyty wykonujcie w `@Transactional(readOnly = true)`, zapisy w `@Transactional`. Przy blokadach stosujcie `READ_COMMITTED`. Mapujcie encje na DTO wewnątrz transakcji, bo projekt ma `open-in-view: false`.
- Każdy właściciel dodaje do kontrolerów opisy Swaggera, obsługiwane kody odpowiedzi i przykłady w swoim pliku Markdown. W testach HTTP użyjcie wzorca z `AuthHttpIntegrationTest`. Testy bazy i współbieżności uruchamiajcie na PostgreSQL przez Testcontainers.

## 3. Osoba 1 – filmy, kategorie i wybór 20 tytułów

Zrealizowany zakres obejmuje 13 operacji HTTP. [Dokumentacja modułu](API_FILMY.md) zawiera kontrakty, przykłady, uprawnienia i scenariusze testowe.

- **F1 – baza i repozytoria.** Migracja `V2__user_selected_movies.sql` dodaje klucz złożony użytkownik–film, indeks po filmie i kaskadowe usuwanie wpisów. `SelectedMovieRepository.findMovieIdsByUserId` udostępnia identyfikatory dla harmonogramu.
- **F2 – katalog i lista.** `MovieService` i `CategoryService` zapewniają CRUD, `MovieSpecifications` łączy filtry, a `SelectedMovieService` pilnuje limitu 20 filmów. Reguły dostępu obejmują publiczny odczyt, zapisy obsługi i prywatną listę klienta.
- **F3 – weryfikacja.** Testy obejmują migrację, walidację, uprawnienia, CRUD, filtrowanie, ponowne logowanie, konflikt usuwania filmu i współbieżny wybór ostatniego tytułu.

## 4. Osoba 2 – sale, dostępność i uprawnienia

Pakiet `room`. **Istnieje** `Room` z nazwą i pojemnością. Baza wymaga dodatniej pojemności i unikalnej nazwy.

### S1. Klasy i metody

| Klasa | Metody do dodania |
|---|---|
| `Room` | `void rename(String name)`, `void changeCapacity(int capacity)` – walidacja przed zmianą. |
| `RoomRepository` | Rozszerz `JpaRepository<Room, Long>` i `JpaSpecificationExecutor<Room>`. Dodaj `findLockedById(Long id)`, `hasOverlap(Long roomId, Instant start, Instant end, Long excludedScreeningId)`, `boolean hasScreenings(Long roomId)` oraz `boolean existsByName(String name)`. |
| `RoomSpecifications` | `Specification<Room> matching(RoomFilter filter)`, `Specification<Room> available(Instant from, Instant to)` – drugie zapytanie wykorzystuje `NOT EXISTS` dla kolidujących seansów. |
| `RoomService` | `RoomResponse create(RoomRequest request)`, `RoomResponse find(Long id)`, `Page<RoomResponse> list(RoomFilter filter, Pageable page)`, `RoomResponse update(Long id, RoomRequest request)`, `void delete(Long id)`. |
| `RoomController` | `create`, `find`, `list`, `update`, `delete` według tabeli. |

**DTO** – `RoomRequest(String name, Integer capacity)`, `RoomResponse(Long id, String name, int capacity)`, `RoomFilter(String name, Integer minCapacity, Integer maxCapacity, Instant availableFrom, Instant availableTo)`.

| HTTP | Dostęp | Wynik |
|---|---|---|
| `GET /api/rooms` | Publiczny | `200`, strona sal, opcjonalne filtry z `RoomFilter` |
| `GET /api/rooms/{id}` | Publiczny | `200`, sala |
| `POST /api/rooms` | Obsługa | `201`, sala |
| `PUT /api/rooms/{id}` | Obsługa | `200`, sala po zmianie |
| `DELETE /api/rooms/{id}` | Obsługa | `204` lub `409`, gdy sala ma seanse |

### S2. Reguły dostępności

- [ ] Waliduj `@NotBlank` i `@Positive`. Przytnij nazwę. Duplikat nazwy daje `409`. Filtr nazwy szuka fragmentu bez rozróżniania wielkości liter. Pojemność filtruj włącznie z granicami. Sortuj po nazwie i ID.
- [ ] W `update` i `delete` najpierw zablokuj salę. Przy dowolnym seansie w historii sali pozwól zmienić nazwę, a zmianę pojemności i usunięcie odrzuć z `409`. Metoda `hasScreenings` uwzględnia również odwołane seanse.
- [ ] W `hasOverlap` i `available` stosuj ten sam warunek dla aktywnych seansów. Przy edycji pomiń seans o `excludedScreeningId`. Przy wyszukiwaniu wolnych sal wymagaj obu granic albo żadnej. Zwróć `400` dla niepełnego lub odwróconego przedziału.

```text
status = SCHEDULED AND startsAt < end AND endsAt > start
```

Przykład wyszukiwania sali od 50 miejsc na dwie godziny

```http
GET /api/rooms?minCapacity=50&availableFrom=2027-01-15T17:00:00Z&availableTo=2027-01-15T19:00:00Z
```

### S3. Wspólne uprawnienia i testy

- [ ] W `SecurityConfig` dodaj publiczny `GET` dla kolekcji i szczegółów sal i seansów oraz `/api/screenings/{id}/availability`. Ogranicz publiczne reguły do tych ścieżek. Wyszukiwanie `selectedOnly=true` wymaga dodatkowej kontroli klienta w module seansów.
- [ ] Ustaw `CUSTOMER` dla `/api/reservations/**`, a `EMPLOYEE` lub `ADMIN` dla `/api/statistics` i zapisów sal i seansów. Zachowaj istniejące reguły kont, katalogu, prywatnej listy i CSRF.
- [ ] `RoomServiceTest` – walidacja, zmiana nazwy używanej sali, blokada zmiany pojemności. `RoomAvailabilityIntegrationTest` – kolizja częściowa, pełna, styk godzin, inna sala, pominięcie własnego seansu i odwołany seans.
- [ ] `RoomHttpIntegrationTest` – CRUD, filtrowanie, błędy `400`, `404`, `409`. `CinemaAccessIntegrationTest` – publiczne odczyty, wszystkie trzy role, brak sesji, brak CSRF i dostęp do prywatnej listy. W teście niewłaściwej roli przekaż poprawny token.
- [ ] Przekaż osobie 3 działające metody blokady i kolizji. Opisz reguły dostępu oraz przykład wyszukiwania w `docs/API_SALE.md`.

## 5. Osoba 3 – harmonogram seansów

Pakiet `screening`. **Istnieją** `Screening`, `ScreeningRepository.findLockedById` i tabela `screenings`. Czas zakończenia jest zapisywany w bazie.

### H1. Status i klasy

- [ ] Dodaj `V3__screening_status.sql` z kolumną `status text NOT NULL DEFAULT 'SCHEDULED'` oraz ograniczeniem do `SCHEDULED` i `CANCELLED`. Istniejące seanse otrzymują `SCHEDULED`. Dodaj migrację do testów w osobnym `ScreeningMigrationIntegrationTest`.
- [ ] Dodaj `ScreeningStatus` z tymi dwiema wartościami. W `Screening` dodaj pole z `@Enumerated(EnumType.STRING)` i `@Column(nullable = false, columnDefinition = "text")`, domyślnie `SCHEDULED`. Dodaj `getStatus()`, `isCancelled()`, `void cancel()` i `void reschedule(Instant startsAt, Instant endsAt)`.
- [ ] Rozszerz istniejące `ScreeningRepository` o `JpaSpecificationExecutor<Screening>`. Zachowaj `findLockedById`. Dodaj `Optional<Long> findRoomIdByScreeningId(Long id)` z jawnym zapytaniem wybierającym tylko ID sali. Dzięki temu przy edycji pierwsze wczytanie encji nastąpi po blokadzie sali.
- [ ] Dodaj `ScreeningSpecifications.matching(ScreeningFilter filter, List<Long> selectedMovieIds)` – filtr filmu, sali, statusu, terminu i opcjonalnie listy klienta.

| Klasa | Metody do dodania |
|---|---|
| `ScreeningService` | `ScreeningResponse create(CreateScreeningRequest request)`, `ScreeningResponse find(Long id)`, `Page<ScreeningResponse> list(ScreeningFilter filter, Pageable page, Long customerId)`, `ScreeningResponse update(Long id, UpdateScreeningRequest request)`, `void delete(Long id)`, `ScreeningResponse cancel(Long id)`. |
| `ScreeningService` – pomocnicze | `Screening lockRoomThenScreening(Long id)`, `void ensureFuture(Instant start)`, `void ensureEditable(Screening screening)`, `void ensureAvailable(Long roomId, Instant start, Instant end, Long excludedId)`. |
| `ScreeningController` | `create`, `find`, `list`, `update`, `delete`, `cancel`. Sprawdź rolę klienta przed przekazaniem ID do filtra wybranych filmów. |

**DTO do utworzenia**

- `CreateScreeningRequest(Long movieId, Long roomId, Instant startsAt)` – dodatnie identyfikatory, wszystkie pola wymagane.
- `UpdateScreeningRequest(Instant startsAt)` – edycja terminu. Dla innego filmu lub sali utwórz nowy seans po usunięciu lub odwołaniu poprzedniego.
- `ScreeningFilter(Long movieId, Long roomId, Instant from, Instant to, ScreeningStatus status, boolean selectedOnly)` – domyślnie `SCHEDULED` i `selectedOnly=false`.
- `ScreeningResponse(Long id, Long movieId, String movieTitle, Long roomId, String roomName, int capacity, Instant startsAt, Instant endsAt, ScreeningStatus status)`.

| HTTP | Dostęp | Wynik |
|---|---|---|
| `GET /api/screenings` | Publiczny, dla `selectedOnly=true` klient | `200`, strona seansów |
| `GET /api/screenings/{id}` | Publiczny | `200`, szczegóły wraz ze statusem |
| `POST /api/screenings` | Obsługa | `201`, nowy seans |
| `PUT /api/screenings/{id}` | Obsługa | `200`, zmieniony termin |
| `DELETE /api/screenings/{id}` | Obsługa | `204`, usunięty przyszły seans bez historii rezerwacji |
| `POST /api/screenings/{id}/cancel` | Obsługa | `200`, seans ze statusem `CANCELLED` |

### H2. Kolejność operacji w transakcji

1. **Tworzenie** – pobierz film przez `MovieRepository`, zablokuj salę przez `RoomRepository.findLockedById`, sprawdź przyszły termin. Wylicz koniec jako `startsAt.plus(Duration.ofMinutes(movie.getDurationMinutes()))`. Sprawdź kolizję i zapisz seans. Brak filmu lub sali daje `404`, kolizja daje `409`.
2. **Edycja** – pobierz ID sali, zablokuj salę, następnie seans. Sprawdź status, przyszły termin i `existsByScreeningId`. Odrzuć zmianę przy historii rezerwacji. Zachowaj pierwotną długość seansu przez `Duration.between(startsAt, endsAt)`. Sprawdź kolizję z pominięciem bieżącego ID.
3. **Usuwanie** – ta sama kolejność blokad. Usuwaj tylko przyszły seans `SCHEDULED` bez rezerwacji. Pozostałe przypadki zwracają `409`.
4. **Odwołanie** – zablokuj salę i seans. Gdy seans jest już odwołany, zwróć aktualny wynik. W pozostałych przypadkach sprawdź przyszły termin, wywołaj `screening.cancel()` oraz `reservationService.cancelForScreening(id, now)` w jednej transakcji. Po błędzie obie zmiany muszą zostać wycofane.
5. **Odczyt** – filtruj według początku seansu, sortuj po `startsAt, id`. Dla `selectedOnly=true` pobierz identyfikatory filmów osoby zalogowanej. Brak sesji daje `401`, brak roli klienta `403`, pusta lista daje pustą stronę. Dla zwykłego odczytu pomiń pobieranie listy.

### H3. Testy i odbiór

- [ ] `ScreeningServiceTest` – wyliczenie końca, zachowanie długości po edycji filmu, odrzucenie przeszłego terminu, edycja i usuwanie przy historii rezerwacji.
- [ ] `ScreeningConcurrencyIntegrationTest` – dwa kolidujące zapisy w jednej sali, dokładnie jeden sukces. Dwa seanse o tej samej godzinie w różnych salach oraz seanse stykające się godzinami przechodzą.
- [ ] `ScreeningHttpIntegrationTest` – pełny CRUD, filtry łączone, lista wybranych filmów, brak sesji, odwołanie i ponowne odwołanie. Sprawdź, czy po odwołaniu można wykorzystać zwolniony termin.
- [ ] Razem z osobą 4 sprawdź wyścig rezerwacji i odwołania. Po zakończeniu obu transakcji odwołany seans ma zero aktywnych rezerwacji. Opisz mechanizm w `docs/API_SEANSE.md`.

Przykładowe utworzenie seansu i filtrowanie

```http
POST /api/screenings
Content-Type: application/json

{"movieId": 1, "roomId": 2, "startsAt": "2027-01-15T18:00:00+01:00"}
```

```http
GET /api/screenings?movieId=1&roomId=2&from=2027-01-15T00:00:00Z&to=2027-01-16T00:00:00Z
GET /api/screenings?selectedOnly=true
```

## 6. Osoba 4 – rezerwacje i raport statystyk

Pakiety `reservation` i `statistics`. **Istnieją** `ReservationService`, `ReservationRepository`, `ReservationView`, `ReservationStatus`, `ReservationCreatedEvent` i `ReservationCancelledEvent`. Serwis już sprawdza limit klienta, pojemność, czas i właściciela.

### R1. API rezerwacji

| Klasa | Metody i zmiany |
|---|---|
| `ReservationController` | `create(principal, request)`, `listOwn(principal, page)`, `findOwn(principal, id)`, `cancelOwn(principal, id)`, `availability(screeningId)`. |
| `ReservationService` | Wykorzystaj istniejące `createForUser(Long userId, Long screeningId, int ticketCount)`, `listOwn(Long userId, Pageable page)`, `findOwn(Long userId, Long reservationId)`, `cancelOwn(Long userId, Long reservationId)`. Dodaj `int cancelForScreening(Long screeningId, Instant now)` i `AvailabilityResponse availability(Long screeningId)`. |
| `ReservationRepository` | Dodaj `boolean existsByScreeningId(Long screeningId)` i `List<Reservation> findAllByScreeningIdAndStatus(Long screeningId, ReservationStatus status)`. Wykorzystaj istniejące `confirmedTickets` i `confirmedTicketsForUser`. |
| `CreateReservationRequest` | Rekord z `Long screeningId` i `Integer ticketCount`. Oba wymagane i dodatnie. |
| `AvailabilityResponse` | Rekord z `Long screeningId, int capacity, long confirmedTickets, long availableTickets, boolean bookingOpen`. |

| HTTP | Dostęp | Wynik |
|---|---|---|
| `POST /api/reservations` | Klient | `201`, `ReservationView` |
| `GET /api/reservations/me` | Klient | `200`, własne rezerwacje, najnowsze najpierw |
| `GET /api/reservations/{id}` | Klient | `200`, własna rezerwacja |
| `POST /api/reservations/{id}/cancel` | Klient | `200`, rezerwacja anulowana |
| `GET /api/screenings/{id}/availability` | Publiczny | `200`, dostępność na dany moment |

- [ ] Uzgodnij z osobą 2 publiczny dostęp do `GET /api/screenings/{id}/availability`. W `ReservationController` podaj pełne ścieżki metod albo wydziel `AvailabilityController` do obsługi tej jednej ścieżki.
- [ ] W `createForUser` po blokadzie seansu sprawdź `screening.isCancelled()`. Dla odwołanego seansu zwróć `409`. Zachowaj istniejące sprawdzenie limitu i pojemności.
- [ ] W `cancelForScreening` zastosuj `@Transactional(propagation = Propagation.MANDATORY)`. Wywołujący ma już blokadę seansu. Pobierz wyłącznie `CONFIRMED`, wywołaj `reservation.cancel(now)` i opublikuj po jednym istniejącym `ReservationCancelledEvent` dla każdej zmiany. Zwróć liczbę zmienionych rezerwacji. Powtórzenie zwraca 0.
- [ ] W `availability` oblicz wolne bilety z pojemności i sumy potwierdzonych biletów. Dla rozpoczętego lub odwołanego seansu zwróć `availableTickets=0` i `bookingOpen=false`. Przy pełnej sali również zamknij rezerwowanie. Ostateczne sprawdzenie dostępności wykonuje `createForUser` pod blokadą.

### R2. Raport i operacje analityczne

| Klasa | Metody do dodania |
|---|---|
| `StatisticsController` | `report(StatisticsFilter filter)` dla `GET /api/statistics`. |
| `StatisticsService` | `StatisticsResponse report(StatisticsFilter filter)`, `CinemaSummary summarize(List<ScreeningStatsRow> rows)`, `List<RoomStatistics> byRoom(List<ScreeningStatsRow> rows)`, `List<MovieStatistics> byMovie(List<ScreeningStatsRow> rows, Map<Long, Long> interestedByMovie)`, `List<TimeSlotStatistics> byTimeSlot(List<ScreeningStatsRow> rows)`. |
| `StatisticsRepository` | `List<ScreeningStatsRow> findScreeningStats(StatisticsFilter filter)` oraz `Map<Long, Long> countInterestedUsers(Set<Long> movieIds)`. Użyj projekcji lub SQL przez `JdbcTemplate`. |
| `StatisticsFilter` | `Instant from, Instant to, Long movieId, Long roomId`. Obie daty wymagane. Filtry filmu i sali opcjonalne. |
| `ScreeningStatsRow` | `screeningId, movieId, movieTitle, roomId, roomName, startsAt, status, capacity, confirmedReservations, cancelledReservations, confirmedTickets` – jeden wiersz na seans. |
| `StatisticsResponse` | `from, to, summary, rooms, movies, timeSlots, emptyScreeningIds`. |

**Endpoint** – `GET /api/statistics?from=2027-01-01T00:00:00Z&to=2027-02-01T00:00:00Z&roomId=2` zwraca `200` dla `EMPLOYEE` i `ADMIN`. Odrzuć brak daty albo `from >= to` z `400`.

| Część odpowiedzi | Pola i sposób wyliczenia |
|---|---|
| `CinemaSummary` | `scheduledScreenings`, `cancelledScreenings`, `confirmedReservations`, `cancelledReservations`, `confirmedTickets`, `occupancyPercent`, `cancellationPercent`. |
| `RoomStatistics` | `roomId, roomName, screeningCount, totalCapacity, confirmedTickets, occupancyPercent`. Suma pojemności obejmuje każdy nieodwołany seans, także pusty. |
| `MovieStatistics` | `movieId, title, screeningCount, confirmedTickets, occupancyPercent, interestedUsers`. Ranking malejąco po biletach, następnie po tytule i ID. |
| `TimeSlotStatistics` | `dayOfWeek, hour, screeningCount, confirmedTickets, occupancyPercent`. Grupuj po lokalnym początku seansu w strefie `Europe/Warsaw`. |
| `emptyScreeningIds` | Identyfikatory seansów `SCHEDULED` z zerową liczbą potwierdzonych biletów. |

**Reguły liczenia**

1. Okres dotyczy `screenings.starts_at`. Pobierz seanse przez `LEFT JOIN` z rezerwacjami, żeby zachować puste seanse. Policz rezerwacje i sumę biletów osobno. W zapytaniu grupuj po seansie, zanim zsumujesz pojemności.
2. Obłożenie to `100 × potwierdzone bilety / suma pojemności seansów SCHEDULED`. Dla zerowej pojemności w okresie zwróć `null`. Odwołane seanse wliczaj do liczby odwołań, pomijaj w obłożeniu, rankingu i analizie godzin.
3. Odsetek anulowań to `100 × anulowane rezerwacje / wszystkie rezerwacje` dla seansów w okresie. Uwzględnij też rezerwacje anulowane wskutek odwołania seansu. Przy braku rezerwacji zwróć `null`. Procenty zaokrąglaj do dwóch miejsc.
4. Zainteresowanie to aktualna liczba klientów mających film na liście. Pobierz ją osobnym zapytaniem grupowanym po `movie_id` z tabeli `user_selected_movies`. Dzięki temu kilka rezerwacji i kilka wyborów tego samego filmu nie zwielokrotni wyników. Aktualna lista pozwala porównać zainteresowanie z rezerwacjami z okresu.
5. Raport opisuje rezerwacje. Do pomiaru rzeczywistej frekwencji potrzebny jest zapis wejść, a do przychodów dane o płatnościach.

### R3. Testy i odbiór

- [ ] `ReservationHttpIntegrationTest` – własne rezerwacje, cudze ID zwracające `404`, błędna liczba biletów, limit, pojemność, powtórne anulowanie, odwołany seans i aktualizacja dostępności.
- [ ] Rozszerz istniejący `ReservationConcurrencyIntegrationTest` o równoczesne odwołanie seansu i rezerwację. Przed ukończeniem `ScreeningService` użyj istniejącego `TransactionTemplate`, zablokuj seans, wywołaj `cancel()` i `cancelForScreening`. Po integracji sprawdź ten sam przypadek przez `ScreeningService.cancel`. Wymuś błąd w trakcie odwołania i sprawdź wycofanie zmian seansu oraz wszystkich rezerwacji.
- [ ] `StatisticsServiceTest` – obłożenie, procent anulowań, brak danych, ranking z remisem, grupowanie godzin i zmiana czasu w Polsce.
- [ ] `StatisticsIntegrationTest` – puste seanse, kilka rezerwacji na jeden seans, odwołany seans, granice okresu, filtry sali i filmu, dwóch klientów zainteresowanych tym samym tytułem. Sprawdź dostęp pracownika i odmowę dla klienta.
- [ ] Udokumentuj przykładową odpowiedź i wszystkie wzory w `docs/API_REZERWACJE_STATYSTYKI.md`.

## 7. Wspólny scenariusz do integracji i prezentacji

Użyjcie dwóch kont klientów i konta pracownika. Daty w testach rezerwacji wyznaczajcie względem bieżącej chwili, żeby testy działały po upływie dat z przykładów.

| Krok | Wykonawca | Oczekiwany wynik |
|---|---|---|
| 1 | Osoba 1 | Pracownik tworzy film trwający 120 minut i dwie kategorie. Obaj klienci dodają film do swoich list. |
| 2 | Osoba 2 | Pracownik tworzy salę na 100 miejsc. Druga sala ma 40 miejsc. Filtr `minCapacity=50` zwraca tylko pierwszą. |
| 3 | Osoba 3 | W pierwszej sali pojawiają się seanse 17:00–19:00 i 19:00–21:00. Próba dodania seansu o 18:00 daje `409`. |
| 4 | Osoba 4 | Pierwszy klient rezerwuje 3 bilety, drugi 1 bilet na pierwszy seans. Przy limicie co najmniej 3 pozostaje 96 wolnych miejsc. |
| 5 | Osoba 4 | Raport pokazuje 2 seanse, 2 rezerwacje, 4 bilety, 2 zainteresowanych klientów, drugi seans pusty i obłożenie 2%. |
| 6 | Osoba 4 | Drugi klient anuluje swoją rezerwację. Raport pokazuje 3 bilety, 1,5% obłożenia i 50% anulowań. |
| 7 | Osoba 3 | Pracownik odwołuje pierwszy seans. Klienci widzą anulowane rezerwacje, termin sali znów jest wolny, a nowa rezerwacja na odwołany seans daje `409`. |
| 8 | Osoba 4 | Raport pokazuje 1 odwołany i 1 pusty seans, 0 potwierdzonych biletów, 0% obłożenia i 100% anulowań. |

**Dodatkowy test raportu** – dla sali na 100 miejsc i dwóch seansów z odpowiednio 80 i 0 potwierdzonymi biletami oczekujcie 40% obłożenia. Dane przygotujcie w teście integracyjnym z odpowiednią liczbą klientów.

## 8. Lista odbioru przed końcowym PR

- [ ] Każdy uruchamia testy własnego modułu i dołącza wynik do PR. Przykład dla osoby 1 w PowerShell.

```powershell
.\gradlew.bat test --tests 'pl.realmadryt.cinema.movie.*' --tests '*SchemaMigrationIntegrationTest'
```

- [ ] Osoba 1 rozszerza `applySecurityRequirements` w `OpenApiConfig` o publiczne odczyty sal, seansów i dostępności. Przy `selectedOnly` opisz warunek zalogowania klienta. W `OpenApiDocsIntegrationTest` sprawdź wszystkie operacje, w tym raport, oraz wymagania sesji i CSRF. Osoba 2 weryfikuje zgodność Swaggera z regułami dostępu.
- [ ] Osoba 3 aktualizuje diagramy w `docs/ARCHITEKTURA.md` o status seansu. Osoba 1 dodaje odnośniki do pozostałych trzech opisów API w `README.md`. Osoba 4 opisuje wyniki wspólnego scenariusza.
- [ ] Uruchomcie pełny zestaw `./gradlew test` lub `.\gradlew.bat test` z działającym Dockerem. Sprawdźcie start na pustej bazie i aktualizację bazy z V1. Każdy przedstawia swój fragment kodu i jeden test.
- [ ] W końcowym PR podajcie wkład każdej osoby, wynik testów, instrukcję demo i linki do dokumentacji. Dodajcie prowadzącą jako Reviewer zgodnie z [planem zespołu](PLAN_ZESPOLU.md).
