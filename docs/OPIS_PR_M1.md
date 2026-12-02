# Propozycja opisu PR M1

Tytuł: **M1: model systemu kina i obsługa kont użytkowników**

## Zakres

- Model obiektowy i migracja PostgreSQL dla użytkowników, filmów i kategorii, sal, seansów oraz rezerwacji.
- Rejestracja klienta i CRUD użytkowników dostępny administratorowi, w tym dodawanie pracownika.
- Logowanie sesyjne, wylogowanie, CSRF, trzy role, walidacja danych, kontrola dostępu i obsługa błędów.
- Wewnętrzny serwis rezerwacji z ograniczeniem liczby biletów, pojemności i blokadą seansu przy współbieżnych operacjach. Publiczne API rezerwacji pozostaje na kolejny etap.
- Gradle Wrapper, Docker Compose, migracje Flyway, konfiguracja CI, dokumentacja API i diagramy.

## Weryfikacja

- `gradlew.bat build` na Java 21 i PostgreSQL 17.7 w Testcontainers: 25 testów zakończonych powodzeniem na kodzie i konfiguracji profilu testowego zapisanych w commicie `a8bf3b3`.
- Osobna baza: start na pustej bazie, migracja V1, logowanie administratora i ponowny start na tej samej bazie zakończone powodzeniem.
- Docker Compose: osobny projekt z bazą na porcie 15433 osiągnął stan `healthy`.

Przed wysłaniem PR ponownie uruchomić pełny build, jeśli kod zmieni się po tym sprawdzeniu, i uzupełnić wynik.

## Prezentacja

Scenariusz rejestracji, logowania, CSRF i wylogowania znajduje się w [API M1](API_M1.md). Pokazać również diagramy, utworzenie pracownika przez administratora, odmowę dostępu do listy użytkowników dla klienta oraz wskazać klasy i testy realizujące te funkcje. Prezentację i podział wystąpień należy uzgodnić z pozostałymi osobami.

## Do uzupełnienia przed oddaniem

- Sprawdzić i zintegrować wkład pozostałych członków zespołu oraz dopisać go zgodnie z rzeczywistym stanem.
- Uzupełnić login GitHub prowadzącej i dodać ją jako Reviewer w końcowym PR `m1 -> main`.
- Zweryfikować termin, prezentację i ewentualne ustalenia z zajęć. Zakres M2/M3 oraz interpretacja limitu biletów wymagają potwierdzenia.

Ten plik jest lokalną propozycją opisu, nie oznacza utworzenia ani wysłania PR.
