# Endpointy API (M1)

Ścieżki względem `http://localhost:8080`. Zaimplementowane w M1 są endpointy kont
użytkowników i uwierzytelniania. Publiczne API rezerwacji powstanie w
<Badge type="info" text="M2" />.

::: tip Interaktywna dokumentacja (Swagger UI)
Po uruchomieniu aplikacji pełna, generowana automatycznie z kodu dokumentacja jest dostępna pod
[`/swagger-ui.html`](http://localhost:8080/swagger-ui.html), a specyfikacja OpenAPI 3 w formacie JSON pod
[`/v3/api-docs`](http://localhost:8080/v3/api-docs). Aby testować chronione endpointy przez „Try it out”:
pobierz token z `GET /api/auth/csrf`, wklej go w **Authorize → csrf**, zaloguj się przez `POST /api/auth/login`,
a następnie pobierz nowy token CSRF (zmienia się po zalogowaniu). Dokumentację można wyłączyć zmienną
`API_DOCS_ENABLED=false`.
:::

## Uwierzytelnianie i sesja

| Metoda | Ścieżka | Dostęp | Wynik |
| --- | --- | --- | --- |
| GET | `/api/auth/csrf` | publiczny | `200` — token CSRF + cookie sesji |
| POST | `/api/auth/register` | publiczny + CSRF | `201` — konto `CUSTOMER` |
| POST | `/api/auth/login` | publiczny + CSRF | `204` + sesja; `401` błędne dane |
| POST | `/api/auth/logout` | zalogowany + CSRF | `204` — koniec sesji |

## Konta użytkowników

| Metoda | Ścieżka | Dostęp | Wynik |
| --- | --- | --- | --- |
| GET | `/api/users/me` | zalogowany | `200` — własne konto |
| PUT | `/api/users/me` | zalogowany + CSRF | `200` — zmiana własnych danych; `400`, `409` |
| POST | `/api/users` | ADMIN + CSRF | `201` — konto `CUSTOMER` lub `EMPLOYEE`; `400`, `409` |
| GET | `/api/users?page=0&size=20` | ADMIN | `200` — strona kont |
| GET | `/api/users/{id}` | ADMIN | `200` / `404` |
| PUT | `/api/users/{id}` | ADMIN + CSRF | `200` — edycja; `400`, `404`, `409` |
| DELETE | `/api/users/{id}` | ADMIN + CSRF | `204`; `404`, `409` |

## Kody odpowiedzi

| Kod | Znaczenie |
| --- | --- |
| `200` / `201` / `204` | sukces (odczyt/utworzenie/operacja bez treści) |
| `400` | błędne dane wejściowe lub nieznane pole JSON |
| `401` | brak uwierzytelnienia (brak ważnej sesji/konta) |
| `403` | brak uprawnień roli lub brak poprawnego tokena CSRF |
| `404` | nie znaleziono zasobu |
| `409` | konflikt: zajęty e-mail, naruszenie ograniczenia, usunięcie siebie |

## Obiekty transferowe (DTO)

| DTO | Pola | Użycie |
| --- | --- | --- |
| `RegisterUserRequest` | `firstName`, `lastName`, `email`, `password` | rejestracja klienta |
| `CreateUserRequest` | jw. + `role` (`CUSTOMER`/`EMPLOYEE`) | administracyjne tworzenie |
| `UpdateUserRequest` | `firstName`, `lastName`, `email` | edycja konta |
| `UserResponse` | `id`, `firstName`, `lastName`, `email`, `role`, `createdAt` | odpowiedź (bez hasła) |

**Walidacja**: imię i nazwisko 1–100 znaków (po przycięciu), poprawny e-mail do 254 znaków,
hasło co najmniej 12 znaków i nie więcej niż 72 bajty UTF-8. Nieznane pola JSON → `400`.

## Przykład: rejestracja z tokenem CSRF

```bash
# 1) pobierz token CSRF i zapisz cookie sesji
TOKEN=$(curl -s -c cookies.txt http://localhost:8080/api/auth/csrf \
  | sed 's/.*"token":"\([^"]*\)".*/\1/')

# 2) zarejestruj klienta (nagłówek wskazany przez headerName: X-CSRF-TOKEN)
curl -i -b cookies.txt -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" -H "X-CSRF-TOKEN: $TOKEN" \
  -d '{"firstName":"Jan","lastName":"Testowy",
       "email":"jan@example.test","password":"TajneHaslo123!"}'
# => HTTP 201, body: {"id":...,"role":"CUSTOMER","createdAt":...}
```

Odpowiedź nie zawiera hasła ani jego hasha. Przy powtórzeniu demonstracji użyj innego
adresu e-mail lub usuń konto przez administratora.
