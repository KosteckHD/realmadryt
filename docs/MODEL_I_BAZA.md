# Weryfikacja modelu i bazy danych (M1)

Dokument opisuje, jak sprawdzono zgodność modelu obiektowego, migracji `V1__cinema_schema.sql` i diagramów z [architektury](ARCHITEKTURA.md). Obejmuje zadania M1-06 (testy migracji i mapowań JPA na PostgreSQL, przegląd ERD) oraz M1-09 (weryfikacja dokumentacji modelu i instrukcji bazy) z [planu](PLAN_ZESPOLU.md). Właściciel: osoba 3.

## 1. Testy

Wszystkie klasy znajdują się w pakiecie `pl.realmadryt.cinema.persistence` w katalogu `src/test/java`.

| Klasa | Co sprawdza | Docker |
| --- | --- | --- |
| `SchemaMigrationIntegrationTest` | Migracja V1 na pustej bazie, typy kolumn, indeksy, wszystkie ograniczenia `CHECK`, `UNIQUE`, `NOT NULL` i klucze obce | tak |
| `JpaMappingIntegrationTest` | Zapis i odczyt encji przez JPA, leniwe relacje, precyzja czasu, relacja filmu z kategoriami, blokada usunięcia sali z seansami | tak |
| `DomainModelInvariantsTest` | Reguły pilnowane w konstruktorach i metodach encji przed zapisem do bazy | nie |
| `SqlStates` | Pomocnicza asercja `assertViolates(kod, operacja)` | — |

Testy schematu zapisują dane zwykłym SQL, z pominięciem klas domenowych. Dzięki temu sprawdzają samą bazę: nawet gdyby kod Javy przepuścił błędne dane, baza nadal je odrzuci. Każdy oczekiwany błąd jest rozpoznawany po kodzie SQLSTATE (`23514` CHECK, `23505` UNIQUE, `23502` NOT NULL, `23503` klucz obcy), więc test nie przejdzie, jeśli zapis zostanie odrzucony z innego powodu.

Start kontekstu Spring w testach integracyjnych jest jednocześnie sprawdzeniem zgodności encji ze schematem: profil testowy ma `spring.jpa.hibernate.ddl-auto=validate`, więc rozbieżność nazwy kolumny lub typu zatrzymuje uruchomienie.

Uruchomienie tylko tych testów:

```bash
./gradlew test --tests 'pl.realmadryt.cinema.persistence.*'
```

W PowerShell: `.\gradlew.bat test --tests 'pl.realmadryt.cinema.persistence.*'`.

## 2. Reguły modelu i miejsca ich sprawdzania

| Reguła | Klasa / metoda | Baza (V1) | Test |
| --- | --- | --- | --- |
| Sala ma dodatnią pojemność | konstruktor `Room` | `CHECK (capacity > 0)` | `roomCapacityMustBePositive`, `roomsHaveUniqueNamesAndDifferentPositiveCapacities` |
| Nazwa sali jest unikalna i niepusta | — | `UNIQUE`, `CHECK (length(trim(name)) > 0)` | `roomsHaveUniqueNamesAndDifferentPositiveCapacities` |
| Sale mają różne pojemności | — | — | jw. (12, 30, 200 miejsc) |
| Film ma dodatnią długość, tytuł niepusty, opis opcjonalny | konstruktor `Movie` | `CHECK` na `duration_minutes` i `title` | `movieDurationMustBePositive`, `moviesRequireTitleAndPositiveDurationButDescriptionIsOptional` |
| Film ma wiele kategorii, kategoria wiele filmów | `Movie.assignCategories` | tabela `movie_categories`, złożony klucz główny | `movieCanHaveManyCategoriesAndCategoryManyMovies`, `oneCategoryCanBeSharedByManyMoviesAndQueriedWithoutDuplicates` |
| Zmiana kategorii filmu nie usuwa kategorii | `Movie.assignCategories` | `ON DELETE CASCADE` tylko w tabeli połączeniowej | `changingMovieCategoriesUpdatesOnlyJoinTable`, `deletingMovieOrCategoryRemovesOnlyTheLink` |
| Nazwa kategorii unikalna bez względu na wielkość liter | — | indeks `categories_name_lower_uidx` na `lower(name)` | `categoryNamesAreUniqueIgnoringCase` |
| Seans kończy się po rozpoczęciu | konstruktor `Screening` | `CHECK (ends_at > starts_at)` | `screeningMustEndAfterItStarts`, `screeningMustEndAfterItStartsAndReferenceExistingMovieAndRoom` |
| Seans wskazuje istniejący film i salę | `@ManyToOne(optional=false)` | klucze obce `movie_id`, `room_id` | jw. |
| Czas to chwila niezależna od strefy | pola `Instant` | `timestamptz` | `entityKeysAreBigintAndTimesAreStoredWithTimeZone`, `screeningTimeIsStoredAsInstantRegardlessOfOffset` |
| Film i sala z seansami nie mogą zostać usunięte | — | klucze obce bez kaskady | `roomOrMovieUsedByScreeningCannotBeDeletedButUnusedRoomCan`, `roomUsedByScreeningCannotBeRemovedThroughJpa` |
| Rezerwacja ma dodatnią liczbę biletów i znany status | konstruktor `Reservation` | `CHECK` na `ticket_count` i `status` | `reservationRequiresPositiveTicketsAndKnownStatus`, `ReservationTest` |
| `cancelled_at` puste dla `CONFIRMED`, wymagane dla `CANCELLED` | `Reservation.cancel` | `CHECK` łączący oba pola | `cancellationTimeMustMatchReservationStatus`, `reservationCancellationIsPersistedWithMicrosecondPrecision` |
| Seansu i użytkownika z historią rezerwacji nie da się usunąć | — | klucze obce | `screeningAndUserWithReservationHistoryCannotBeDeleted` |
| E-mail unikalny, zapisany małymi literami i bez spacji na brzegach | `UserService` (normalizacja) | `UNIQUE`, `CHECK (email = lower(trim(email)))` | `usersRejectBlankNamesUnnormalizedOrDuplicateEmailAndUnknownRole` |
| Rola to `CUSTOMER`, `EMPLOYEE` albo `ADMIN`, zapisana jako tekst | `@Enumerated(EnumType.STRING)` | `CHECK (role IN ...)` | `allThreeRolesAreAccepted`, `userWithRoleIsStoredAsTextAndReadBack` |
| Edycja danych kontaktowych nie zmienia roli ani hasła | `User.changeContactDetails` | — | `changingContactDetailsKeepsRoleAndPassword` |

Zasady usuwania danych w skrócie:

```mermaid
flowchart LR
  M[Film] -- ma seanse --> X1((blokada))
  R[Sala] -- ma seanse --> X2((blokada))
  S[Seans] -- ma rezerwacje --> X3((blokada))
  U[Użytkownik] -- ma rezerwacje --> X4((blokada))
  M -- usunięcie --> MC[Wpisy movie_categories]
  C[Kategoria] -- usunięcie --> MC
  MC -. kategorie i filmy pozostają .- K[(bez zmian)]
```

Blokada oznacza błąd klucza obcego w bazie. Przez API zostanie on zamieniony przez `ApiErrors` na odpowiedź `409`.

## 3. Przegląd diagramów względem migracji V1

| Element | Diagram klas | ERD | Migracja V1 | Wynik |
| --- | --- | --- | --- | --- |
| `User` / `USERS` | pola i `changeContactDetails()` | `email UK` | zgodne, plus `CHECK` normalizacji e-maila | zgodne |
| `Movie` / `MOVIES` | pola i `assignCategories()` | — | `description` może być `NULL` | zgodne |
| `Category` / `CATEGORIES` | `id`, `name` | brak `UK` przy `name` | unikalny indeks na `lower(name)` | zgodne, opisane pod ERD |
| `MOVIE_CATEGORIES` | relacja `0..*`–`0..*` | `PK,FK` obu kolumn | złożony klucz główny, kaskada tylko na wpisy | zgodne |
| `Room` / `ROOMS` | `name`, `capacity` | `name UK` | `UNIQUE`, `CHECK (capacity > 0)` | zgodne |
| `Screening` / `SCREENINGS` | `startsAt`, `endsAt` | FK do filmu i sali | `CHECK (ends_at > starts_at)`, indeks `(room_id, starts_at)` | zgodne |
| `Reservation` / `RESERVATIONS` | pola i `cancel(Instant)` | FK do użytkownika i seansu | `CHECK` statusu i `cancelled_at` | zgodne |

Liczba encji, tabel, kolumn i relacji na obu diagramach odpowiada migracji i klasom Javy. Indeksy z punktu 5 reguł migracji istnieją w bazie (`indexesFromArchitectureDocumentExist`).

## 4. Uwagi do decyzji zespołu

Poniższe punkty nie blokują M1. Zgodnie z zasadą niezmienności V1 ewentualne zmiany schematu należy dodać jako kolejną migrację.

1. **Białe znaki w nazwach.** `CHECK (length(trim(x)) > 0)` odrzuca nazwy złożone ze spacji. Funkcja `trim()` w PostgreSQL usuwa jednak tylko spacje, więc wartość złożona np. z samego tabulatora przechodzi przez bazę. Dla kont nie ma to znaczenia, bo DTO mają `@NotBlank`. DTO filmów, kategorii i sal (M2) też powinny mieć `@NotBlank`. Jeśli zespół chce pełnej ochrony w bazie, migracja V2 może zastąpić te warunki wyrażeniem `x ~ '\S'`.
2. **Pojemność sali po przypisaniu seansów.** Architektura zakłada, że pojemności sali z seansami nie można zmienić. Baza tego nie wymusza; regułę musi sprawdzać serwis sal w M2 (właściciel: osoba 3).
3. **Nakładanie się seansów.** Baza nie blokuje dwóch seansów w tej samej sali i czasie. Zgodnie z architekturą chroni przed tym serwis z blokadą wiersza sali (M2). Alternatywą jest ograniczenie `EXCLUDE USING gist` z rozszerzeniem `btree_gist`; to decyzja do podjęcia przy implementacji repertuaru.

## 5. Instrukcja bazy

Instrukcję z README sprawdzono pod kątem zgodności z `compose.yaml`, `.env.example` i `application-local.yml`: nazwy zmiennych (`POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD`, `POSTGRES_PORT`) są takie same we wszystkich trzech miejscach, a domyślny port 5432 jest wspólny. README zawierało tylko polecenia PowerShell; dopisano wariant dla macOS i Linuxa.

## 6. Wynik weryfikacji

- Scenariusze SQL z `SchemaMigrationIntegrationTest` (30 oczekiwanych odrzuceń oraz poprawne zapisy) sprawdzono ręcznie na PostgreSQL z migracją V1: każdy zakończył się oczekiwanym kodem SQLSTATE.
- `DomainModelInvariantsTest`: 5 testów, wszystkie przechodzą.
- Pełny build na PostgreSQL 17.7 w Testcontainers: wynik do uzupełnienia po uruchomieniu `./gradlew build` przed oddaniem.
