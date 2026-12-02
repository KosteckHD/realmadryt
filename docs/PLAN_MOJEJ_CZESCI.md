# Plan Twojej implementacji i przekazania projektu

Data planu: 2 grudnia 2026. Znaczniki wskazują stan prac w lokalnym repozytorium; zadania zależne od zespołu i oddania pozostają otwarte. Ten dokument jest planem, nie plikiem kontekstu wykonanego projektu.

## 1. Rezultat Twojej części

Przygotujesz fundament, na którym pozostałe osoby mogą rozwijać swoje moduły: uruchamialny backend, schemat całej domeny, komplet kont i uprawnień, konwencje API, testy wspólnych reguł i później poprawny transakcyjnie rdzeń rezerwacji. Koledzy uzupełnią swoje funkcje, testy i dokumentację według [planu zespołu](PLAN_ZESPOLU.md).

Priorytet to oddanie M1 3 grudnia 2026 według PDF. Orientacyjny nakład Twojego M1: 8-12 godzin skupionej pracy przy równoległej pomocy zespołu; dla osoby zaczynającej Spring Security/JPA może być większy. Rdzeń rezerwacji po M1: dodatkowo około 4-6 godzin. Szacunki nie są gwarancją terminu i nie zawierają oczekiwania na ustalenia prowadzącej.

## 2. Kolejność M1

### Krok 0. Ustalenia i kontrakty (około 30 minut)

- [ ] Przekazać zespołowi trzy dokumenty startowe i przypisać nazwiska do osób 2-4.
- [ ] Uzgodnić założenie o liczbie biletów bez numeracji miejsc; zebrać znane ustalenia z zajęć, które mogą zmieniać ten plan.
- [ ] Przyjąć role, DTO i endpointy M1 z [architektury](ARCHITEKTURA.md).
- [x] Utworzyć gałąź etapu `m1` z `main`; zadania własne prowadzić na krótkiej gałęzi z prefiksem `codex/`.
- [ ] Ustalić login prowadzącej do końcowego PR i dokładną godzinę oddania, jeśli była podana poza PDF.

Rezultat: wspólny kontrakt. Po jego uzgodnieniu osoba 2 może tworzyć DTO, osoba 3 planować testy bazy, osoba 4 przygotowywać scenariusze i testy API. Nie czekają na wykonanie całej Twojej części.

### Krok 1. Szkielet i powtarzalne uruchomienie (około 1 godziny)

Zadanie zespołu: M1-01.

- [ ] Wygenerować projekt Java 21 / Spring Boot 4.2.0 / Gradle zgodny z dokumentacją; sprawdzić dostępność właściwego JDK i działanie Dockera u zespołu.
- [x] Dodać Gradle Wrapper (`gradlew`, `gradlew.bat`, pliki wrappera); zapisać dokładne wersje w README. Osoby w zespole nie muszą instalować globalnego Gradle.
- [ ] Dodać MVC, JPA, Security, Validation, PostgreSQL, Flyway oraz odpowiednie moduły testowe. Przy inicjalizacji sprawdzić nazwy starterów właściwe dla wybranej wersji Boot.
- [x] Dodać `compose.yaml` z bazą, trwałym wolumenem i healthcheckiem; przypiąć wersję obrazu. Nie używać zmiennego `latest`.
- [ ] Dodać konfigurację `local` i `test`, wzór zmiennych `.env.example` i `.gitignore`. Baza i startowy administrator korzystają z lokalnych/env danych dostępowych.
- [x] Dodać podstawowe CI budujące aplikację i uruchamiające testy; na runnerze dostępny Docker dla Testcontainers.
- [x] Udokumentować pierwsze polecenia startu. Dane demonstracyjne, jeśli potrzebne, ładować jawnie w profilu demonstracyjnym.

Warunek odbioru: aplikacja startuje z bazą, Wrapper uruchamia build, repozytorium nie wymaga plików z Twojego IDE. Pierwsze uruchomienie może wymagać pobrania zależności z sieci.

### Krok 2. Pełny model i migracja (około 1,5-2 godzin)

Zadanie zespołu: M1-02. Osoba 3 równolegle przygotowuje M1-06 i M1-09.

- [x] Dodać encje `User`, `Movie`, `Category`, `Room`, `Screening`, `Reservation` i enumy `Role`, `ReservationStatus`.
- [x] Wykonać migrację V1: siedem tabel wraz z `movie_categories`, ograniczenia, klucze obce i uzgodnione indeksy.
- [ ] Dodać proste metody domenowe i bezpieczne mapowania JPA. Nie dodawać jeszcze pełnych kontrolerów pozostałych modułów.
- [x] Ustawić `ddl-auto=validate`; uruchomić pustą bazę, a potem aplikację drugi raz, bez utraty danych i ponownego tworzenia schematu.
- [x] Porównać ERD oraz diagram klas z faktycznym kodem i migracją.
- [ ] Udostępnić zespołowi stabilny model; dalsze zmiany uzgadniać, nie przepisywać niezależnie V1.

Warunek odbioru: model całego systemu istnieje w kodzie i bazie, a nie wyłącznie w dokumentacji. Testy osoby 3 potwierdzają między innymi wiele kategorii filmu, dodatnią pojemność sali i poprawne referencje rezerwacji.

### Krok 3. Konta, walidacja i CRUD (około 2-2,5 godziny)

Zadanie zespołu: M1-03; DTO i mapper dostarcza osoba 2 w M1-05.

Planowane klasy: `UserRepository`, `UserService`, `UserController`, `AuthController`, DTO i `UserMapper`. Podział kontrolerów powinien jasno oddzielać rejestrację od operacji administracyjnych.

- [x] `registerCustomer(request)` tworzy wyłącznie klienta i hashuje hasło przez skonfigurowany `PasswordEncoder`.
- [x] `createUser(request)` jest operacją administratora, umożliwiającą utworzenie klienta lub pracownika.
- [x] Dodać odczyt/listę, edycję i usunięcie użytkownika; listy stronicować.
- [x] Dodać `getCurrentUser()` i `updateOwnProfile()`; dane sesji identyfikują konto po niezmiennym id, aby zmiana e-maila nie psuła sesji.
- [ ] Normalizować e-mail i mapować naruszenie jego unikalności na `409`, również przy równoległym zapisie.
- [x] Odrzucać nieznane pola w DTO kont; walidować dane przed zapisem. Nie umożliwiać zmiany roli przez DTO profilu.
- [ ] Wprowadzić `ProblemDetail` i spójne mapowanie błędów walidacji, braku rekordu i konfliktów. Opisać również błędy filtrów bezpieczeństwa.
- [x] Ustalić usuwanie: konto bez rezerwacji można usunąć fizycznie; konto z historią daje `409`. Administrator nie usuwa siebie. To pozwala pokazać rzeczywiste DELETE bez niszczenia historii.

Warunek odbioru: CRUD działa dla administratora, zwykły klient widzi i zmienia jedynie własny profil. Odpowiedzi nigdy nie zawierają hasła ani hasha.

### Krok 4. Uwierzytelnianie i autoryzacja (około 1,5-2 godzin)

Zadanie zespołu: M1-04. Osoba 4 rozwija M1-07 przeciwko uzgodnionym endpointom.

Planowane elementy: `SecurityConfig`, `UserDetailsService`, principal z id konta, handlery odpowiedzi JSON, endpoint CSRF i lokalny bootstrap administratora.

- [x] Zdefiniować publiczne endpointy i role zgodnie z macierzą; nie zostawiać szerokiego `permitAll` na ścieżkach użytkowników.
- [x] Skonfigurować logowanie standardowym filtrem Spring Security pod `/api/auth/login`, sesję, wylogowanie i CSRF. API zwraca `401`/`403`, a nie przekierowanie do HTML.
- [x] Dodać publiczne `/api/auth/csrf`, pobranie świeżego tokena po logowaniu i dokumentację cookie + nagłówka CSRF.
- [x] Tworzyć administratora z env tylko w przewidzianym trybie lokalnym, jeśli nie istnieje; nie drukować hasła.
- [x] Kontrolę administracyjną zastosować również na operacjach serwisu. Sprawdzić brak eskalacji roli przez rejestrację i edycję profilu.
- [x] Rozwiązać unieważnienie dostępu do usuniętego konta: sprawdzać jego istnienie dla uwierzytelnionych żądań lub jawnie unieważniać powiązane sesje. Wybrany wariant opisać i przetestować.

Warunek odbioru: zalogowany klient, pracownik i administrator dostają tylko właściwe uprawnienia. Poprawne dane logowania faktycznie tworzą sesję, a wylogowanie ją kończy.

### Krok 5. Integracja, dokumentacja i oddanie (około 1,5-2 godzin)

Zadanie zespołu: M1-11, wraz z M1-08 do M1-10 pozostałych osób.

- [ ] Zintegrować DTO, testy i dokumentację kolegów; usunąć rozbieżności między implementacją a architekturą.
- [ ] Uruchomić testy poniżej. Zanotować faktyczne komendy i wyniki w opisie PR, bez deklarowania testów niewykonanych.
- [ ] Sprawdzić instrukcję od czystej bazy w odrębnym środowisku testowym; nie usuwać zespołowych danych demonstracyjnych.
- [ ] README uzupełnić o wymagane JDK/Docker, konfigurację, start bazy, migracje, uruchomienie, testy i przykładową sekwencję API.
- [x] Uzupełnić dokumentację rzeczywistych klas i metod realizujących wymagania; same nazwy modułów z planu nie zastępują tej dokumentacji.
- [ ] Przejrzeć prezentację i scenariusz osoby 4; każdy przećwiczy omówienie swojej części.
- [ ] Przygotować PR `m1 -> main` z zakresem, autorami, wynikami, ograniczeniami i prowadzącą jako Reviewer. Dalszy merge zgodnie z trybem oddawania ustalonym na zajęciach.

Warunek odbioru: komplet M1 można uruchomić i pokazać na komputerze innej osoby. Przygotowanie dokumentacji i testów jest częścią etapu, a nie zadaniem zostawionym po terminie.

## 3. Weryfikacja M1

Poniższe polecenia i scenariusze opisują wymagany zakres weryfikacji. Szczegóły uruchomienia oraz aktualne testy podaje README i dokument API.

Po dodaniu Wrappera przewidywane komendy Windows:

```powershell
docker compose up -d db
.\gradlew.bat clean test
.\gradlew.bat build
.\gradlew.bat bootRun --args='--spring.profiles.active=local'
```

Nazwę usługi `db` i konfigurację należy utrzymać w tworzonym Compose albo odpowiednio poprawić instrukcję. Testy integracyjne mają być podłączone do `test` w tym planie; jeśli zostanie wydzielone `integrationTest`, komenda musi znaleźć się w README i CI. `build` standardowo obejmuje testy, więc w rutynowym sprawdzeniu wystarczy jeden build; oddzielne polecenie testów pomaga przy diagnozie.

| Obszar | Scenariusze, które muszą przejść | Główny autor testów |
| --- | --- | --- |
| Schemat | Start z pustej bazy, ponowny start, zgodność JPA, FK, CHECK, unikalność e-maila | Osoba 3 |
| Model | Jeden film w kilku kategoriach; sale o różnych pojemnościach; referencje seansu/rezerwacji | Osoba 3 |
| Walidacja | Błędny e-mail, puste imiona, limity pól, niedozwolona rola i nieznane pola | Osoba 2 |
| Rejestracja | `201`, hashowanie hasła, duplikat `409`, wymuszenie roli klienta | Ty i osoba 4 |
| Sesja | Dobry/zły login, świeży CSRF po loginie, odczyt `/me`, logout, brak dostępu po logout | Osoba 4 |
| CRUD | Tworzenie pracownika, odczyt, edycja, lista, DELETE nieużywanego konta, brak usunięcia siebie | Osoba 4 |
| Autoryzacja | Anonimowy `401` z poprawnym CSRF przy zapisie; klient/pracownik `403` do admina; administrator ma dostęp | Osoba 4 |
| Uprawnienia do danych | Klient nie odczytuje i nie edytuje cudzego profilu przez podmianę id | Osoba 4 |
| Bezpieczeństwo odpowiedzi | Brak haseł/hashy; brak CSRF daje `403`; usunięte konto nie korzysta ze starej sesji | Ty i osoba 4 |

Testy wymagają prawdziwej bazy PostgreSQL w kontenerze, aby sprawdzić migracje i zachowanie ograniczeń. Szybkie testy walidacji i metod domenowych nie muszą uruchamiać Springa ani kontenera.

## 4. Twoja dodatkowa część po M1: rdzeń rezerwacji

To M2-05 oraz integracja M2-07; zakres etapu potwierdzamy z prowadzącą. Nie trzeba tego wykonywać przed oddaniem M1.

1. Udostępnić osobie 4 podpisy `ReservationService.createForUser(userId, screeningId, ticketCount)`, `findOwn(userId, reservationId)`, `listOwn(userId, pageable)`, `cancelOwn(userId, reservationId)` i uzgodnić DTO odpowiedzi. Wyniki serwisu nie uzależniają logiki domeny od DTO żądań HTTP.
2. Dodać odpowiednie zapytania repozytorium: blokada seansu, sumy biletów, pobieranie rezerwacji z kontrolą właściciela.
3. Zaimplementować tworzenie i anulowanie z regułami z architektury. Każda zmiana dostępności uzyskuje tę samą blokadę seansu.
4. Dodać zdarzenia po utworzeniu i anulowaniu, aby osoba 4 mogła podłączyć e-mail w M3 bez zmieniania rdzenia.
5. Sprawdzić wartości graniczne: 0, liczba ujemna, dokładnie x, x+1, kilka rezerwacji tej samej osoby, dokładna pojemność sali, brak miejsc, miniony seans, dwukrotne anulowanie, cudza rezerwacja.
6. Wykonać testy współbieżności na PostgreSQL: ostatni bilet, limit użytkownika, anulowanie równoległe z tworzeniem. Testy używają oddzielnych transakcji i połączeń; asercje weryfikują końcową sumę biletów.
7. Zintegrować kontroler osoby 4 z realnymi seansami osoby 3 i katalogiem osoby 2. Udokumentować kontrakt, blokady i ograniczenia.

Warunek przekazania: osoba 4 dodaje warstwę REST oraz e-maile, korzystając z gotowego i sprawdzonego serwisu. Nie musi samodzielnie projektować mechanizmu współbieżności.

## 5. Wspólne zasady implementacji

- Małe PR powiązane z konkretnymi zadaniami; po wspólnej integracji każdy uruchamia testy swojego obszaru.
- DTO nie przyjmują encji i pól zarządzanych przez serwer. Id właściciela rezerwacji zawsze z sesji.
- Walidacja wejścia, reguły domenowe i ograniczenia bazy uzupełniają się; żaden poziom nie zastępuje pozostałych.
- Nowe migracje po zatwierdzeniu V1, bez ręcznego poprawiania schematu na komputerze kolegi.
- Dokumentacja wskazuje rzeczywiste klasy/metody i przykłady odpowiedzi. Plan pozostaje oznaczony jako plan; wykonany stan opisuje osobna dokumentacja.
- Wymagane funkcje mają pierwszeństwo przed frontendem, dodatkowymi frameworkami i rozszerzeniami domeny.

## 6. Kiedy przekazać projekt dalej

Są dwa punkty przekazania:

1. **Po szkielecie i kontraktach M1**: koledzy rozpoczynają swoje małe zadania M1. Wystarczają plany, API i działający szkielet; nie czekają na końcowy plik kontekstu.
2. **Po Twojej części M1**, a opcjonalnie po rdzeniu rezerwacji: na Twoją prośbę powstaje właściwy plik kontekstu dla kolejnego agenta, sporządzony z aktualnego repozytorium. Nie wpisujemy do niego planowanych funkcji jako gotowych.

Przykładowa późniejsza prośba: „Wygeneruj kontekst projektu dla osoby 2 i jej agenta na podstawie aktualnego kodu; wskaż zadania pozostałe do wykonania”. Można też poprosić o jeden wspólny plik z sekcjami dla wszystkich osób.

## 7. Co powinien zawierać przyszły plik kontekstu

Proponowana późniejsza ścieżka: `docs/przekazanie/KONTEKST_PROJEKTU.md`. Ten plik nie jest tworzony na etapie planowania.

- Faktyczny stan na konkretny dzień: gałąź, commit, lokalne niezacommitowane zmiany i aktywny etap.
- Cel przedmiotu, potwierdzony zakres etapu i istotne założenia prowadzącej.
- Sposób startu z czystego checkoutu, wymagane wersje, zmienne środowiskowe bez ich tajnych wartości i komendy testów.
- Zaimplementowane klasy, endpointy, schemat, migracje, role, sekwencja sesji/CSRF i wzorce rozszerzania.
- Wykonane testy z faktycznymi wynikami oraz testy niewykonane wraz z powodem.
- Lista ukończonych zadań i pozostałych ID, z właścicielem, zależnościami, plikami oraz kryterium akceptacji.
- Uzgodnione kontrakty między modułami i obszary wymagające wspólnej zmiany.
- Znane błędy, ograniczenia i decyzje wymagające potwierdzenia.
- Kolejność najbliższych kroków dla wskazanej osoby, docelowa gałąź PR oraz obowiązki dokumentacji i demo.

Kontekst powinien pozwolić agentowi kontynuować na istniejącym kodzie bez ponownego projektowania fundamentu. Nie zastępuje aktualnego kodu, testów ani instrukcji repozytorium i nie może zawierać haseł.

## 8. Pierwsze zadanie do rozpoczęcia implementacji

Rozpocząć od M1-01 i M1-02, następnie M1-03/M1-04 przy równoległym M1-05/M1-06/M1-07 zespołu. Po pełnej weryfikacji M1 przygotować oddanie. Rdzeń rezerwacji rozwijać jako część uzgodnionego M2.
