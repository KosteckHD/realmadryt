# Uruchomienie

## Wymagania

- **JDK 21**,
- **Docker** (lokalna baza PostgreSQL oraz testy integracyjne).

## Konfiguracja

Skopiuj `.env.example` do `.env` i ustaw własne wartości (dane bazy, konto administratora,
limit biletów). Plik `.env` jest poza kontrolą wersji — nie zawiera sekretów w repozytorium.

```bash
POSTGRES_DB=cinema
POSTGRES_USER=cinema
POSTGRES_PASSWORD=<własne-hasło>
POSTGRES_PORT=5432
ADMIN_EMAIL=admin@example.test
ADMIN_PASSWORD=<własne-hasło-min-12-znaków>
MAX_TICKETS_PER_USER_PER_SCREENING=4
```

## Baza danych

```bash
docker compose up -d db
```

Docker Compose wczytuje `.env` automatycznie. Aplikacja uruchamiana przez Gradle wymaga
tych samych zmiennych w środowisku procesu.

## Build i testy

```bash
./gradlew build         # Linux / macOS
# .\gradlew.bat build   # Windows (PowerShell)
```

## Uruchomienie aplikacji

```bash
./gradlew bootRun --args='--spring.profiles.active=local'
```

Przy starcie Flyway wykonuje migrację schematu, a w profilu `local` powstaje konto
administratora z `ADMIN_EMAIL` / `ADMIN_PASSWORD`. Aplikacja nasłuchuje na
`http://localhost:8080`.

## Szybki test działania

```bash
# rejestracja klienta (pełna sekwencja z CSRF — patrz: Endpointy API)
TOKEN=$(curl -s -c cookies.txt http://localhost:8080/api/auth/csrf \
  | sed 's/.*"token":"\([^"]*\)".*/\1/')
curl -i -b cookies.txt -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" -H "X-CSRF-TOKEN: $TOKEN" \
  -d '{"firstName":"Jan","lastName":"Testowy",
       "email":"jan@example.test","password":"TajneHaslo123!"}'
# => HTTP 201
```

Pełny scenariusz demonstracji: [Endpointy API](/api) i [Bezpieczeństwo](/bezpieczenstwo).
