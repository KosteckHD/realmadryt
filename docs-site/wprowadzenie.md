# Wprowadzenie

## Temat projektu

Backend **systemu obsługi jednego kina**, które ma wiele sal o różnej pojemności.
Projekt realizowany zespołowo w ramach przedmiotu **Technologie obiektowe**.

## Zakres kamienia milowego M1

M1 obejmuje fundament całego systemu:

- **kompletny model obiektowy** — encje domenowe odwzorowujące dziedzinę kina,
- **kompletny model bazodanowy** — schemat PostgreSQL tworzony migracją Flyway,
- **rejestracja użytkownika przez REST**,
- **operacje CRUD na użytkowniku** — utworzenie, odczyt, modyfikacja, usunięcie,
- **uwierzytelnianie i autoryzacja** — logowanie sesyjne oraz role i uprawnienia.

Dodatkowo powstał wewnętrzny, transakcyjny [rdzeń rezerwacji](/rezerwacje), który jest
podstawą pod publiczne API rezerwacji w etapie M2.

## Przyszłe funkcjonalności M2 i M3


| Funkcjonalność | Etap |
| --- | --- |
| Publiczne REST API rezerwacji | M2 |
| CRUD filmów i kategorii, wyszukiwanie | M2 |
| Zarządzanie salami i repertuarem (seanse) | M2 |
| Rekomendacje filmów | M3 |
| Statystyki | M3 |
| Powiadomienia e-mail | M3 |


## Struktura dokumentacji

- [Technologie i narzędzia](/technologie) — stos technologiczny.
- [Architektura](/architektura) — podział na pakiety i przepływ warstw.
- [Model obiektowy](/model) i [Model bazodanowy](/baza-danych) — diagramy i opis.
- [Bezpieczeństwo](/bezpieczenstwo) — uwierzytelnianie i autoryzacja.
- [Endpointy API](/api) — pełny kontrakt M1.
- [Klasy i metody](/klasy-i-metody) — która klasa realizuje którą funkcję.
- [Rdzeń rezerwacji](/rezerwacje) — wewnętrzny serwis transakcyjny.
- [Testy i jakość](/testy) oraz [Uruchomienie](/uruchomienie).
