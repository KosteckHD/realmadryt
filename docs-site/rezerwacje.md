# Rdzeń rezerwacji

::: info Status
W M1 gotowy jest **wewnętrzny, transakcyjny serwis rezerwacji** wraz z encją, repozytorium
i zdarzeniami. **Publiczne REST API rezerwacji** zostanie dodane w **M2**, a wysyłka
powiadomień e-mail w **M3**.
:::

## Klasy pakietu `reservation/`

| Klasa | Rola |
| --- | --- |
| `Reservation` | encja rezerwacji; niezmienniki w konstruktorze, metoda `cancel(now)` |
| `ReservationStatus` | enum `CONFIRMED` / `CANCELLED` |
| `ReservationRepository` | zapytania Spring Data JPA (własne rezerwacje, sumy biletów) |
| `ReservationService` | logika transakcyjna rezerwacji |
| `ReservationView` | DTO odpowiedzi (bez danych użytkownika) |
| `ReservationCreatedEvent` | zdarzenie po utworzeniu rezerwacji |
| `ReservationCancelledEvent` | zdarzenie po anulowaniu rezerwacji |

## Metody `ReservationService`

| Metoda | Działanie |
| --- | --- |
| `createForUser(userId, screeningId, ticketCount)` | tworzy rezerwację po kontroli limitów |
| `findOwn(userId, reservationId)` | odczyt własnej rezerwacji |
| `listOwn(userId, pageable)` | stronicowana lista własnych rezerwacji |
| `cancelOwn(userId, reservationId)` | anuluje własną rezerwację (idempotentnie) |

## Reguły transakcyjne

Tworzenie rezerwacji w jednej transakcji:

1. sprawdza dodatnią liczbę biletów i istnienie użytkownika,
2. pobiera seans z blokadą `PESSIMISTIC_WRITE` (`SELECT ... FOR UPDATE`),
3. po blokadzie sprawdza, że seans się nie rozpoczął, sumę potwierdzonych biletów na seans
   oraz sumę biletów danego użytkownika,
4. odrzuca żądanie przekraczające pojemność sali lub limit biletów,
5. zapisuje rezerwację i publikuje zdarzenie `ReservationCreatedEvent`.

```mermaid
flowchart TD
  A[createForUser] --> B{ticketCount > 0?}
  B -- nie --> X[400]
  B -- tak --> C[blokada seansu<br/>SELECT FOR UPDATE]
  C --> D{seans w przyszłości?}
  D -- nie --> Y[409]
  D -- tak --> E{pojemność i limit OK?}
  E -- nie --> Z[409]
  E -- tak --> F[zapis CONFIRMED]
  F --> G[publikacja zdarzenia]
```

- **Odporność na współbieżność**: blokada seansu serializuje równoległe rezerwacje, więc
  nie da się przekroczyć pojemności ani limitu przy jednoczesnych żądaniach.
- **Anulowanie** sprawdza właściciela i jest idempotentne (ponowne anulowanie nic nie zmienia).
- **Zdarzenia** publikowane przez serwis będą w M3 obsłużone przez nasłuch
  `@TransactionalEventListener(AFTER_COMMIT)` — e-mail wyśle się dopiero po zatwierdzeniu
  transakcji.

## Testy

Zachowanie weryfikują testy współbieżności na realnym PostgreSQL (Testcontainers):
dwa żądania o ostatni bilet, próba przekroczenia limitu przez jednego klienta oraz
anulowanie równoległe z rezerwacją. Szczegóły: [Testy i jakość](/testy).
