# realmadryt

Projekt grupowy z przedmiotu Technologie obiektowe: system do obsługi jednego kina z wieloma salami.

## Stan projektu

Na 2 grudnia 2026 implementacja jest w toku: powstały szkielet, migracja, model JPA, obsługa kont i serwis rezerwacji. Kompilacja, testy jednostkowe oraz testy HTTP i współbieżności na PostgreSQL zostały uruchomione. Nadal potrzebne są dalsze testy i integracja zespołu. Dokumenty planu opisują również przyszłe funkcje.

## Dokumentacja startowa

- [Plan zespołu](docs/PLAN_ZESPOLU.md) - wymagania z PDF, terminy, zadania dla czterech osób i kryteria oddania.
- [Architektura](docs/ARCHITEKTURA.md) - proponowany stos, model obiektowy i bazodanowy, uprawnienia oraz kontrakty API.
- [Plan Twojej części](docs/PLAN_MOJEJ_CZESCI.md) - kolejność implementacji, zależności, testy i warunki przekazania pracy dalej.
- [API M1 i demonstracja](docs/API_M1.md) - aktualne endpointy, sesja, CSRF i sposób prezentacji.
- [Kontekst dla zespołu i agentów](docs/przekazanie/KONTEKST_PROJEKTU.md) - stan kodu, zadania dla czterech osób i zasady kontynuacji.

Według otrzymanych slajdów termin oddania M1 to **3 grudnia 2026**. Zakresy M2 i M3 są propozycją zespołu do potwierdzenia z prowadzącą.

## Konfiguracja robocza

Planowany zestaw: Java 21, Spring Boot 4.2.0, Gradle Wrapper 9.1.0, PostgreSQL 17.7. Skopiuj `.env.example` do `.env`, ustaw własne dane i uzgodniony limit biletów. Docker Compose odczytuje `.env` automatycznie, lecz aplikacja uruchamiana bezpośrednio przez Gradle wymaga ustawienia tych zmiennych również w środowisku procesu.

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

Testy wymagają działającego Dockera oraz, przy pierwszym uruchomieniu, dostępu do repozytoriów Gradle i obrazów kontenerów. Konto administratora w profilu `local` tworzone jest z `ADMIN_EMAIL` i `ADMIN_PASSWORD`; hasło powinno mieć 12 znaków i nie więcej niż 72 bajty UTF-8. Limit `MAX_TICKETS_PER_USER_PER_SCREENING` musi być dodatni; wartość w przykładzie jest demonstracyjna. Profil `local` sprawdzono na osobnej bazie PostgreSQL i zmienionym porcie HTTP: migracja wykonała się przy pierwszym starcie, a konto administratora działało także po restarcie. Compose sprawdzono na porcie 15433; w razie zajętego portu 5432 ustaw ten sam wolny `POSTGRES_PORT` w `.env` i w środowisku aplikacji.

Metody `ReservationService` publikują zdarzenia w transakcji. Przyszły odbiorca wiadomości e-mail musi korzystać z `@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)`, aby nie wysyłać powiadomienia dla wycofanej transakcji. Testy na PostgreSQL obejmują równoczesną rezerwację ostatniego miejsca, limit użytkownika oraz anulowanie i tworzenie rezerwacji.
