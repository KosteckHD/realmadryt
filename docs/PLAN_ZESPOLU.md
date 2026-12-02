# Plan zespołu: system obsługi kina

Data planu: 2 grudnia 2026. Podział i zakresy dalszych etapów są propozycją. Bieżący stan kodu i zadania do przekazania opisuje [kontekst projektu](przekazanie/KONTEKST_PROJEKTU.md).

## 1. Źródło wymagań i zakres ustaleń

Źródło: przekazany plik `wprowadzenie (1).pdf`, 12 slajdów, Technologie obiektowe, dr inż. Joanna Kosińska, listopad 2026. Numery poniżej oznaczają strony tego PDF.

Treść slajdów służy jako specyfikacja przedmiotu. Wybory architektury, przydziały osób i proponowane etapy M2/M3 są decyzjami planistycznymi, a nie dodatkowymi wymaganiami prowadzącej.

| Wymaganie potwierdzone w PDF | Strony | Jak je pokryjemy |
| --- | --- | --- |
| Zespół czteroosobowy; każdy etap kończy działający prototyp | 2 | Czterech właścicieli zadań; demo i testy na każdym etapie |
| Jedno kino, wiele sal różnej wielkości | 3 | Model `Room` z pojemnością; obsługa w proponowanym M2 |
| Dodawanie pracownika: imię, nazwisko, poprawny e-mail; różne uprawnienia | 3 | M1: administrator tworzy konto `EMPLOYEE`, walidacja i role |
| CRUD filmów; film może mieć wiele kategorii | 3 | Relacja wiele-do-wielu w modelu M1; działające API w proponowanym M2 |
| Maksymalnie x biletów na seans | 4 | Model M1; konfigurowalny limit i kontrola pojemności w proponowanym M2 |
| Wyszukiwanie, polecanie, statystyki, e-maile | 4 | Wyszukiwanie w proponowanym M2, pozostałe funkcje w proponowanym M3 |
| M1: kompletny model obiektowy i bazodanowy | 5 | Diagram klas, ERD, wszystkie podstawowe encje i migracja całego modelu |
| M1: rejestracja REST i pełny CRUD użytkowników | 5 | Publiczna rejestracja klienta i API administracyjne |
| M1: autentykacja i autoryzacja | 5 | Spring Security, sesja, role i kontrola dostępu |
| Java, Gradle, Spring Boot; oceniany backend | 6 | Backend REST; prezentacja przez klienta HTTP |
| Dokumentacja `.md`, schematy, technologie, opis klas/metod i endpointów | 7 | Aktualizowana dokumentacja każdej wykonanej funkcji |
| GitHub, opisane branche, szczegółowe commity i PR | 8-9 | Osobne gałęzie etapów, przeglądy i opisy wkładu |
| Każdy etap: PR i prowadząca jako Reviewer | 9 | Końcowa lista oddania; trzeba ustalić jej login GitHub |
| Prezentacja kodu i działania w formie `.ppt` | 10 | Materiał do prezentacji i przygotowane scenariusze demo |

M1 obejmuje model całego docelowego systemu, a nie wyłącznie tabelę użytkowników. Pełne usługi filmów, seansów czy rezerwacji nie są wymienione jako wymagane funkcje M1. Przyjmujemy konserwatywnie, że na M1 wykonamy również encje JPA i migrację całego uzgodnionego modelu, nie tylko rysunki; sposób oceny modelu warto potwierdzić.

## 2. Terminy i priorytety

| Zdarzenie | Data według slajdów | Działanie |
| --- | --- | --- |
| Oddanie M1 | 03.12.2026 | Najbliższy termin: jutro względem daty planu |
| Prezentacja M1 i określenie funkcji M2 | 10.12.2026 | Przygotować demo, kod do omówienia i prezentację |
| Oddanie M2 | 17.12.2026 | Zakres zatwierdzić po spotkaniu 10.12 |
| Prezentacja M2 i określenie funkcji M3 | 14.01.2027 | Rok wynika z kontynuacji harmonogramu listopad/grudzień 2026 |
| Oddanie M3 | 21.01.2027 | Zakres zatwierdzić po spotkaniu 14.01 |
| Prezentacja końcowa | Na slajdzie: `28.01->26.01?` | Data niejednoznaczna; potwierdzić z prowadzącą |

PDF nie podaje godzin oddania. Terminy z materiału trzeba porównać z bieżącymi ustaleniami na zajęciach. Za każdy etap można dostać 10 pkt: kod 4, dokumentacja i opisy 2, prezentacja kodu i działania 4. Łącznie 30 pkt. Slajdy przewidują -1 pkt za każde rozpoczęte trzy dni spóźnienia i wymagają zgłoszenia spóźnienia.

Na 2-3 grudnia priorytetem jest pełne M1. Jeśli zabraknie czasu, ograniczamy dodatki do prezentacji i interfejsu; wymagania modelu, CRUD, uwierzytelniania i uprawnień pozostają częścią oddania.

## 3. Podział odpowiedzialności

Osoba 1 to Ty. Pozostałe oznaczenia należy zastąpić nazwiskami lub loginami GitHub. Orientacyjny podział całkowitego wysiłku: Ty 45-50%, osoba 2 około 17-20%, osoba 3 około 18-20%, osoba 4 około 15%. To szacunek zakresu, nie miara liczby commitów.

| Osoba | Główna odpowiedzialność | Co dostaje od Ciebie |
| --- | --- | --- |
| 1 - Ty | Fundament, pełny model, konta i bezpieczeństwo, rdzeń rezerwacji, integracja | Odpowiadasz za wspólne decyzje i usuwanie blokad |
| 2 | Filmy, kategorie, wyszukiwanie i proste rekomendacje | Gotowe encje, baza, role, walidacja i format odpowiedzi |
| 3 | Sale, seanse i statystyki | Gotowe encje, baza, role i uzgodnione kontrakty rezerwacji |
| 4 | API rezerwacji, e-maile i materiały demonstracyjne | Gotowa logika rezerwowania z ochroną przed przekroczeniem limitów |

Każdy właściciel rozwija kod swojego modułu, jego testy, dokumentację endpointów i fragment prezentacji. Ty przeglądasz i integrujesz zmiany; nie przejmujesz automatycznie wszystkich testów i opisów kolegów. Każdy powinien umieć wyjaśnić własny kod podczas prezentacji.

## 4. M1: zadania czterech osób

Identyfikatory zadań można skopiować do GitHub Issues. Część M1 została już wykonana; aktualny stan podaje plik przekazania.

| ID | Właściciel | Zadanie i rezultat | Zależność / kryterium odbioru |
| --- | --- | --- | --- |
| M1-01 | Ty | Szkielet Spring Boot, Gradle Wrapper, PostgreSQL w Compose, konfiguracja profili i CI | Projekt buduje się Wrapperem; konfiguracja nie zawiera sekretów |
| M1-02 | Ty | Zamrożenie modelu; wszystkie encje, relacje i migracja V1 | Model pokrywa cały zakres; start na pustej bazie; zgodność z ERD |
| M1-03 | Ty | Repozytorium użytkowników, serwis, normalizacja e-maila, rejestracja i CRUD | Publicznie powstaje tylko klient; pełny CRUD administracyjny działa |
| M1-04 | Ty | Logowanie, wylogowanie, sesja, role, CSRF, odpowiedzi błędów | Testy rozróżniają błędne dane, brak logowania i brak uprawnień |
| M1-05 | Osoba 2 | DTO rejestracji, tworzenia i edycji użytkownika, odpowiedzi i `UserMapper`; testy walidacji | Kontrakt z architektury; brak pola roli w rejestracji i hasła w odpowiedzi |
| M1-06 | Osoba 3 | Testy integracyjne migracji i mapowań JPA na PostgreSQL; przegląd ERD | Pusta baza startuje; relacja filmu z wieloma kategoriami i ograniczenia bazy sprawdzone |
| M1-07 | Osoba 4 | Testy HTTP uwierzytelniania/uprawnień i CRUD; przykłady zapytań | Scenariusze dla anonimowego, klienta, pracownika i administratora |
| M1-08 | Osoba 2 | Dokumentacja walidacji i kontraktów użytkownika | Opisy wskazują faktyczne klasy i metody po implementacji |
| M1-09 | Osoba 3 | Weryfikacja dokumentacji modelu i instrukcji bazy | ERD i pola odpowiadają migracji; instrukcja działa u tej osoby |
| M1-10 | Osoba 4 | Szkic prezentacji M1 i scenariusz demo | Model, CRUD, logowanie i odmowa dostępu pokazane krok po kroku |
| M1-11 | Ty | Integracja, przegląd, test czystego startu i przygotowanie PR | Całe M1 spełnia listę oddania; ustalony Reviewer |

Po przygotowaniu szkieletu i kontraktu DTO zadania M1-05, M1-06 i M1-07 można wykonywać równolegle. Testy integracyjne kończą się po udostępnieniu implementacji. Ty zachowujesz odpowiedzialność za M1-01 do M1-04 i M1-11, więc wykonujesz największą część pierwszego etapu.

## 5. Proponowane M2: katalog, repertuar i rezerwacje

Ten zakres nie został wyszczególniony w PDF; należy uzgodnić go 10 grudnia.

| ID | Właściciel | Zakres | Kryterium gotowości |
| --- | --- | --- | --- |
| M2-01 | Osoba 2 | CRUD filmów i kategorii, przypisywanie wielu kategorii | Film ma 0..n kategorii; walidacja; usuwanie używanego filmu daje kontrolowany konflikt |
| M2-02 | Osoba 2 | Wyszukiwanie po tytule i kategorii, paginacja | Wyniki filtrowania poprawne; brak duplikatów po połączeniu kategorii |
| M2-03 | Osoba 3 | CRUD sal z różnymi pojemnościami | Pojemność dodatnia; zmiana/usunięcie nie psuje istniejących seansów |
| M2-04 | Osoba 3 | Tworzenie, lista i edycja seansów | Film i sala istnieją; czas poprawny; brak nakładania seansów w jednej sali również współbieżnie |
| M2-05 | Ty | `ReservationService`, limit x, transakcje i blokady | Nie da się przekroczyć pojemności ani limitu użytkownika dwoma równoległymi żądaniami |
| M2-06 | Osoba 4 | REST tworzenia, listowania i anulowania własnych rezerwacji | Kontroler wywołuje gotowy serwis; cudze rezerwacje niedostępne |
| M2-07 | Ty | Integracja scenariusza film -> seans -> rezerwacja | Działa na danych utworzonych przez API i po ponownym uruchomieniu |
| M2-08 | Każdy w swoim module | Testy, dokumentacja klas/metod, endpointy i część prezentacji | Artefakty zgodne z działającym kodem |

Kolejność integracji: katalog i sale -> seanse -> rdzeń rezerwacji -> API rezerwacji. Osoba 4 może wcześniej przygotować testy kontrolera z atrapą serwisu. Udostępnienie przez Ciebie podpisów metod `ReservationService` jest punktem odblokowania jej pracy.

## 6. Proponowane M3: rekomendacje, statystyki i e-maile

Ten zakres wymaga uzgodnienia 14 stycznia.

| ID | Właściciel | Zakres | Kryterium gotowości |
| --- | --- | --- | --- |
| M3-01 | Osoba 2 | Proste rekomendacje na podstawie kategorii rezerwowanych filmów | Wynik deterministyczny; przy braku historii lista popularnych nadchodzących filmów |
| M3-02 | Osoba 3 | Statystyki rezerwacji i wykorzystania sal w okresie | Zliczane aktywne rezerwacje i bilety; anulowane pomijane; uprawnienia pracownika/admina |
| M3-03 | Osoba 4 | E-mail po utworzeniu/anulowaniu rezerwacji, lokalny SMTP do demonstracji | Wiadomość zawiera właściwy seans i liczbę biletów; wysyłka dopiero po zatwierdzeniu transakcji |
| M3-04 | Ty | Przegląd integracji, testy przekrojowe i poprawki wspólnego fundamentu | Cała ścieżka działa; błędy SMTP nie cofają rezerwacji |
| M3-05 | Każdy w swoim module | Uzupełnienie dokumentacji i prezentacji końcowej | Cztery osoby potrafią pokazać i wyjaśnić swój fragment |

Wersja podstawowa nie wymaga uczenia maszynowego do rekomendacji. Statystyki opisują rezerwacje, nie rzeczywiste przychody, bo model nie obejmuje płatności.

## 7. Współpraca w GitHub

1. Gałęzie etapów muszą nazywać się `m1`, `m2`, `m3`, zgodnie ze slajdami. Każda powstaje z aktualnej gałęzi głównej. `m2` tworzymy po dodaniu M1 do głównej, `m3` po dodaniu M2.
2. Na życzenie właściciela projektu obecnie pracujemy na jednej gałęzi etapu `m1`; przed równoległą pracą uzgadniamy obszary i kolejność zmian, a przed wypchnięciem pobieramy aktualny stan. Zmiany na `main` przez PR etapu.
3. Jeden końcowy PR etapu kierujemy do gałęzi głównej. W opisie podajemy zakres, wkład osób, dokumentację, wykonane testy, sposób demo i znane ograniczenia. Dodajemy prowadzącą jako Reviewer; sam link do kodu nie spełnia tego warunku ze slajdów.
4. Commity opisują konkretne działanie i powód. Przykład: `M1: dodaj walidację e-maila i blokadę duplikatów kont`. Zmian schematu nie ukrywamy w commicie dotyczącym innej funkcji.
5. Migracje zatwierdzonego etapu pozostają niezmienne. Nowe zmiany dostają kolejne numery Flyway; przed równoległą pracą uzgadniamy numerację.
6. Wspólne pliki, zwłaszcza konfigurację bezpieczeństwa i początkową migrację, integrujesz Ty. Koledzy zgłaszają potrzebne zmiany w PR, zamiast niezależnie przepisywać fundament.

Wersja M1 jest przygotowana na gałęzi `m1`; `main` jest gałęzią główną. PR i dodanie prowadzącej wymagają osobnego sprawdzenia na GitHub.

## 8. Lista oddania każdego etapu

- [ ] Działający prototyp uruchamia się według README na innym komputerze zespołu.
- [ ] Testy właściwe dla etapu przechodzą na PostgreSQL; wynik i komenda są podane w PR.
- [ ] Dokumentacja `.md` zawiera technologie, diagramy, faktyczne klasy/metody i opis endpointów z przykładami.
- [ ] Opracowano prezentację w formacie wymaganym przez prowadzącą: slajdy mówią `.ppt`; akceptację `.pptx` warto potwierdzić.
- [ ] Przygotowano demo działania i fragmenty kodu do wyjaśnienia przez każdego autora.
- [ ] Końcowy PR ma pełny opis i prowadzącą jako Reviewer.
- [ ] Sprawdzono termin i sposób zgłoszenia; ewentualne spóźnienie zgłoszono.

## 9. Ustalenia do potwierdzenia

| Pytanie | Przyjęcie do planu | Kiedy rozstrzygnąć |
| --- | --- | --- |
| Co dokładnie oznacza x i jaka jest jego wartość? | Konfigurowalny limit łącznej liczby aktywnie zarezerwowanych biletów jednego użytkownika na jeden seans; bez wpisywania arbitralnego x na stałe | Przed implementacją M2; model liczby biletów gotowy w M1 |
| Czy wymagane są numerowane miejsca i osobne bilety? | Rezerwacja przechowuje liczbę biletów; bez numeracji miejsc | Najlepiej przed zamrożeniem modelu M1; wpływa na model |
| Jaki jest szczegółowy zakres M2/M3? | Propozycja z sekcji 5 i 6 | Na zajęciach określających zakres |
| Co oznacza kompletny model na M1? | Diagramy, wszystkie podstawowe encje JPA i pełna migracja modelu | Przy najbliższym kontakcie z prowadzącą |
| Jakiego formatu prezentacji oczekuje prowadząca? | `.ppt` według PDF | Przed przygotowaniem finalnego pliku |
| Kiedy jest finał i o której oddajemy etapy? | Brak godziny i niejednoznaczny zapis finału | Sprawdzić kanał przedmiotu / ustalenia z zajęć |
| Jaki jest login GitHub prowadzącej i członków zespołu? | Do uzupełnienia | Przed zgłoszeniem PR M1 |

## 10. Granice zakresu

Nie planujemy w wersji podstawowej płatności, wielu kin, map miejsc, infrastruktury chmurowej ani rozbudowanego frontendowego panelu. Te funkcje nie wynikają ze slajdów. Najpierw pełny backend i materiały oceniane; prosty frontend można dodać później, jeśli zespół będzie miał czas.

Plik kontekstu przekazania znajduje się w [kontekście projektu](przekazanie/KONTEKST_PROJEKTU.md); należy aktualizować go po istotnych zmianach.
