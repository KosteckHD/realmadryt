# Testy i jakość

## Uruchomienie testów

```bash
docker compose up -d db     # testy integracyjne wymagają Dockera
./gradlew build             # kompilacja + testy
```

## Zakres testów

| Zestaw | Co sprawdza |
| --- | --- |
| `AuthHttpIntegrationTest` | rejestracja, logowanie, CSRF, odmowa dostępu, administracyjny CRUD, utrata dostępu po usunięciu konta |
| `UserDtoValidationTest` | walidacja DTO (imię, nazwisko, e-mail, hasło) |
| `UserServiceRulesTest`, `UserServiceTest` | reguły serwisu kont (unikalność e-maila, uprawnienia) |
| `CinemaPrincipalTest` | tożsamość w sesji, brak hasła w principalu |
| `ReservationServiceTest`, `ReservationTest` | logika rezerwacji i niezmienniki encji |
| `ReservationConcurrencyIntegrationTest` | trzy scenariusze równoległych operacji na PostgreSQL |

## Rodzaje testów

- **Jednostkowe** — reguły domenowe i walidacja, bez bazy.
- **Integracyjne** — pełna ścieżka HTTP oraz operacje bazodanowe na **realnym
  PostgreSQL** uruchamianym przez **Testcontainers** (ten sam typ bazy co produkcyjnie).

## Weryfikacja ograniczeń i współbieżności

Testy współbieżności sprawdzają faktyczne sumy w bazie (nie tylko kody HTTP): np. przy
dwóch równoczesnych żądaniach o ostatni bilet tylko jedno kończy się sukcesem, a łączna
liczba potwierdzonych biletów nie przekracza pojemności sali.
