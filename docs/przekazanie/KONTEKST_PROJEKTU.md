# Kontekst projektu dla zespołu i agentów kodujących

Stan opisany na 2 grudnia 2026, na podstawie lokalnej gałęzi `m1` po commicie `8177521`; późniejsze zmiany sprawdź przez `git log` i `git status`. Dokument jest punktem startowym, a aktualny kod, testy i ustalenia prowadzącej są ważniejsze niż stary opis. Nazwiska i loginy osób 2–4 należy dopisać po uzgodnieniu.

## Cel i wymagania

Projekt zespołu czteroosobowego z Technologii obiektowych: backend systemu jednego kina z wieloma salami. Wymagania pochodzą z przekazanych slajdów: Java, Gradle, Spring Boot; kompletny model obiektowy i bazodanowy oraz rejestracja REST, CRUD użytkowników, uwierzytelnianie i autoryzacja w M1. Dalszy system ma obsługiwać filmy w wielu kategoriach, sale, seanse, limit biletów, wyszukiwanie, rekomendacje, statystyki i e-maile. Backend jest oceniany; frontend nie jest wymagany do przedstawienia działania.

Według slajdów: M1 03.12.2026, prezentacja i ustalenie M2 10.12, oddanie M2 17.12, ustalenie M3 14.01.2027, oddanie M3 21.01.2027. Ostateczna prezentacja ma niejednoznaczną datę w slajdach. Godziny, zakresy M2/M3 i termin finału potwierdzić u prowadzącej. Każdy etap wymaga PR do `main` i prowadzącej jako Reviewer; jej login jest nieustalony.

## Faktyczny stan kodu

| Obszar | Co już jest | Co pozostaje |
| --- | --- | --- |
| Fundament | Java 21, Spring Boot 4.2.0, Gradle Wrapper 9.1.0, PostgreSQL 17.7, Docker Compose, Flyway, CI i profil testowy | Sprawdzić start na komputerach pozostałych osób oraz CI po publikacji |
| Model | Encje `User`, `Movie`, `Category`, `Room`, `Screening`, `Reservation`, enumy, powiązanie wiele-do-wielu i migracja V1 | Uzgodnić ewentualne zmiany domeny i dodawać kolejne migracje |
| Konta M1 | REST rejestracji, profil, administracyjny CRUD, walidacja, role, logowanie sesyjne, CSRF, wylogowanie, obsługa błędów | Przegląd zespołu, demonstracja i końcowy PR; patrz [API M1](../API_M1.md) |
| Rezerwacje | Wewnętrzny `ReservationService`, limity, blokada seansu, anulowanie, zdarzenia i testy współbieżności | Brak publicznego API rezerwacji, repertuaru i integracji z modułami zespołu |
| Pozostałe funkcje | Encje filmu, kategorii, sali i seansu istnieją | CRUD filmów i sal, repertuar, wyszukiwanie, rekomendacje, statystyki i e-mail jeszcze nie zaimplementowane |

Walidacja wykonana lokalnie: `gradlew.bat build` przeszedł dla kodu i konfiguracji profilu testowego z commita `a8bf3b3`: 25 testów, 0 błędów, w tym testy HTTP i PostgreSQL/Testcontainers. `743f9c2` zawiera wcześniejszą poprawkę precyzji czasu; `9adb82a` testuje mapowanie kategorii JPA. Aplikację uruchomiono na pustej osobnej bazie, sprawdzono migrację, logowanie administratora i ponowny start. Compose sprawdzono na porcie 15433. Przed oddaniem każdy powinien uruchomić testy na aktualnym kodzie; wynik nie dowodzi działania na innym komputerze ani działania CI na GitHub.

## Podział pracy

Osoba 1 to autor fundamentu. Przewidziano dla niego większy udział, około 45–50% całkowitego wysiłku. Pozostali mają własne zadania i wyjaśniają je na prezentacji; nie należy przypisywać im autorstwa wykonanego już kodu bez ustalenia.

| Osoba | Zadania | Pierwszy krok i kryterium odbioru |
| --- | --- | --- |
| 1 — autor fundamentu | Integracja, przegląd wspólnych zmian, bezpieczeństwo kont i rdzeń rezerwacji; test przekrojowy film → seans → rezerwacja | Uruchomić projekt, zebrać zmiany, przygotować PR `m1 -> main` i ustalić Reviewer; nie scalać bez procedury zespołu |
| 2 — filmy | W proponowanym M2 CRUD filmów i kategorii, przypisywanie wielu kategorii, wyszukiwanie; w proponowanym M3 proste rekomendacje | Użyć istniejących `movie/Movie.java` i `Category.java`; dodać kontrolery, serwisy, repozytoria, DTO, testy i opis API; film może mieć wiele kategorii, role z macierzy w architekturze |
| 3 — repertuar | W proponowanym M2 sale i seanse; w proponowanym M3 statystyki | Użyć `room/Room.java`, `screening/Screening.java`; walidować pojemność i czasy, chronić przed nakładającymi się seansami współbieżnie, napisać testy PostgreSQL i dokumentację |
| 4 — rezerwacje i demonstracja | REST tworzenia/listowania/anulowania własnych rezerwacji na gotowym serwisie; w proponowanym M3 e-maile; przygotowanie prezentacji | Zapoznać się z `ReservationService`, `ReservationView`, zdarzeniami i CSRF; użytkownik pochodzi z sesji, cudza rezerwacja niedostępna; testy i dokumentacja API |

Dokładne zakresy M2 i M3 są propozycją, nie zostały podane w slajdach; potwierdzić na zajęciach. Szczegółowe identyfikatory M2-01…M3-05 są w [planie zespołu](../PLAN_ZESPOLU.md). Pierwotne zadania M1-05–M1-09 zostały w dużej części zrealizowane we wspólnym fundamencie; nie trzeba powtarzać kodu, należy go przejrzeć, sprawdzić u siebie i uzupełnić braki. Prezentacja i zapoznanie się z własnym obszarem pozostają zadaniami zespołu.

## Kluczowe kontrakty

- `ReservationService.createForUser(userId, screeningId, ticketCount)`, `findOwn(userId, reservationId)`, `listOwn(userId, pageable)`, `cancelOwn(userId, reservationId)` zwracają widok domenowy `ReservationView`. Publiczny kontroler powinien brać identyfikator z `CinemaPrincipal`, nigdy z pola żądania.
- Tworzenie/anulowanie blokuje seans; sumy potwierdzonych biletów liczone są po blokadzie. Przy edycji seansu należy korzystać z uzgodnionej blokady, by nie naruszyć pojemności. Nakładanie seansów w sali wymaga blokady sali; szczegóły w [architekturze](../ARCHITEKTURA.md).
- Limit `MAX_TICKETS_PER_USER_PER_SCREENING` jest dodatni. Założenie: maksymalna łączna liczba aktywnie zarezerwowanych biletów jednej osoby na jeden seans; wartość `4` w przykładzie jest demonstracyjna, a znaczenie i wartość `x` wymagają uzgodnienia z prowadzącą. Brak numerowanych miejsc jest również założeniem.
- Zdarzenia `ReservationCreatedEvent` i `ReservationCancelledEvent` publikowane są w transakcji. E-mail powinien korzystać z `@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)`; obecnie nie ma mechanizmu trwałego ponawiania wiadomości.
- Publiczne rejestrowanie tworzy tylko `CUSTOMER`, administrator tworzy `CUSTOMER` lub `EMPLOYEE`. Logowanie używa sesji i `POST /api/auth/login` z danymi formularza. Zmiany wymagają tokena CSRF i cookie; pełny kontrakt w [API M1](../API_M1.md).
- `V1__cinema_schema.sql` jest podstawą wspólnego schematu. Po rozpoczęciu współpracy nie przerabiać zatwierdzonej migracji, tylko uzgadniać i dodawać kolejne wersje Flyway. Nie udostępniać haseł, `.env`, danych klientów ani sekretów w Git.

## Uruchomienie i praca z agentem

1. Po udostępnieniu zdalnej gałęzi pobrać repozytorium i przełączyć się na `m1`: `git clone --branch m1 <adres-repozytorium>`. Przed zmianami sprawdzić `git status` i aktualne commity. Istnieje też `main`, gałąź główna do końcowego PR.
2. Wymagane: JDK 21, Docker Desktop i dostęp do pobrania zależności. Skopiować `.env.example` do `.env`, ustawić własne hasła i port; identyczne zmienne ustawić dla procesu aplikacji. Szczegółowe komendy Windows i instrukcja konta administratora są w [README](../../README.md).
3. Uruchomić bazę `docker compose up -d db`, testy `./gradlew test` (Windows: `gradlew.bat test`) i aplikację w profilu `local` według README. W przypadku zajętego portu ustawić `POSTGRES_PORT` w `.env` i w środowisku aplikacji.
4. W poleceniu dla agenta podać swoją osobę i zadanie, załączyć ten plik oraz poprosić o sprawdzenie aktualnego kodu, dokumentów, statusu Git i testów przed zmianami. Agent ma kontynuować projekt w istniejących pakietach, chronić cudze zmiany i nie uznawać propozycji za potwierdzone wymagania.
5. Zgodnie z preferencją właściciela używana jest jedna gałąź etapu `m1` obok głównej `main`. Przed równoległą pracą podzielić pliki, często uzgadniać zmiany i pobierać stan zdalny; konflikty rozwiązywać wspólnie. Po zamknięciu M1 ewentualne `m2` tworzyć z `main` dopiero po dodaniu M1, według slajdów. Nie przepisywać historii współpracowników.

## Do ustalenia i oddania

- Nazwiska, loginy GitHub i przypisanie osób 2–4; konto prowadzącej do Reviewer.
- Potwierdzenie `x`, miejsc numerowanych, zakresu M2/M3, dat i wymaganego formatu prezentacji (`.ppt` w slajdach).
- Każda osoba uruchamia projekt i sprawdza własny obszar. Wspólnie przygotować prezentację, demo oraz szczegółowy opis wkładu.
- Zintegrować wkład zespołu i przejść ponownie pełny build; wystawić PR `m1 -> main` z opisem prac i prowadzącą jako Reviewer. Lokalny szkic opisu: [OPIS_PR_M1](../OPIS_PR_M1.md).
