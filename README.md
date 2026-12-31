# System obsługi kina

Projekt zespołowy realizowany w ramach przedmiotu Technologie obiektowe. Aplikacja wspiera obsługę jednego kina z wieloma salami o różnej pojemności.

## Stan projektu

M1 obejmuje model obiektowy i bazodanowy, konta użytkowników, uwierzytelnianie, autoryzację i serwis rezerwacji z kontrolą limitów i pojemności sali. W M2 działają już CRUD filmów i kategorii, wyszukiwanie oraz prywatna lista do 20 filmów. Kolejne zadania obejmują sale, repertuar, API rezerwacji i statystyki.

## Dokumentacja

- [Plan pracy M2](docs/PLAN_PRACY_4_OSOBY.md) — podział zadań, kontrakty między modułami i scenariusz integracji.
- [API filmów i kategorii](docs/API_FILMY.md) — katalog, filtrowanie, lista klienta i przykłady.

- [Plan projektu](docs/PLAN_ZESPOLU.md) — wymagania, harmonogram, zadania i kryteria odbioru.
- [Architektura](docs/ARCHITEKTURA.md) — model obiektowy i bazodanowy, uprawnienia oraz kontrakty API.
- [API M1 i demonstracja](docs/API_M1.md) — endpointy, sesja, CSRF oraz przykłady żądań.
- [Kontrakty i walidacja kont](docs/KONTRAKTY_UZYTKOWNIKA.md) — DTO użytkownika, reguły walidacji i ich testy.
- [Weryfikacja modelu i bazy](docs/MODEL_I_BAZA.md) — testy migracji i mapowań JPA, przegląd diagramów względem schematu.

Zakresy M2 i M3 opisane w planie mają charakter propozycji do uzgodnienia z prowadzącą.

## Technologie i uruchomienie

Projekt wykorzystuje Java 21, Spring Boot 4.2.0, Gradle Wrapper 9.1.0, PostgreSQL 17.7, Flyway i Docker Compose. Plik `.env.example` zawiera wzór konfiguracji bazy i konta administratora. Po skopiowaniu go do `.env` należy ustawić własne dane. Docker Compose odczytuje `.env` automatycznie; aplikacja uruchamiana przez Gradle wymaga tych samych zmiennych w środowisku procesu.

Przykładowe uruchomienie w PowerShell (zmienne ustaw na własne wartości, identyczne jak w `.env`):

```powershell
docker compose up -d db
$env:POSTGRES_DB = 'cinema'
$env:POSTGRES_USER = 'cinema'
$env:POSTGRES_PASSWORD = '<haslo-bazy-z-env>'
$env:POSTGRES_PORT = '5432' # albo inny wolny port, zgodny z .env
$env:ADMIN_EMAIL = 'admin@example.test'
$env:ADMIN_PASSWORD = '<haslo-administratora>'
$env:MAX_TICKETS_PER_USER_PER_SCREENING = '4'
.\gradlew.bat build
.\gradlew.bat bootRun --args='--spring.profiles.active=local'
```

Odpowiednik dla macOS i Linuxa (bash/zsh). Polecenie `set -a` eksportuje zmienne z `.env` do środowiska aplikacji, więc nie trzeba ustawiać ich drugi raz:

```bash
cp .env.example .env   # następnie ustaw własne hasła w .env
docker compose up -d db
set -a; source .env; set +a
./gradlew build
./gradlew bootRun --args='--spring.profiles.active=local'
```

Testy wymagają działającego Dockera oraz, przy pierwszym uruchomieniu, dostępu do repozytoriów Gradle i obrazów kontenerów. Konto administratora w profilu `local` tworzone jest z `ADMIN_EMAIL` i `ADMIN_PASSWORD`; hasło powinno mieć 12 znaków i nie więcej niż 72 bajty UTF-8. Limit `MAX_TICKETS_PER_USER_PER_SCREENING` musi być dodatni; wartość w przykładzie jest demonstracyjna. Profil `local` sprawdzono na osobnej bazie PostgreSQL i zmienionym porcie HTTP: migracja wykonała się przy pierwszym starcie, a konto administratora działało także po restarcie. Compose sprawdzono na porcie 15433; w razie zajętego portu 5432 ustaw ten sam wolny `POSTGRES_PORT` w `.env` i w środowisku aplikacji.

Metody `ReservationService` publikują zdarzenia w transakcji. Przyszły odbiorca wiadomości e-mail musi korzystać z `@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)`, aby nie wysyłać powiadomienia dla wycofanej transakcji. Testy na PostgreSQL obejmują równoczesną rezerwację ostatniego miejsca, limit użytkownika oraz anulowanie i tworzenie rezerwacji.

## Prezentacja
Prezentacja dotycząca `M1` znajduje się w pliku [M1_prezentacja](./M1_prezentacja.pdf)
