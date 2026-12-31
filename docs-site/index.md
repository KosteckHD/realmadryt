---
layout: home

hero:
  name: System obsługi kina
  text: Dokumentacja M1
  tagline: Backend jednego kina z wieloma salami — model, konta użytkowników, uwierzytelnianie i autoryzacja.
  actions:
    - theme: brand
      text: Rozpocznij
      link: /wprowadzenie
    - theme: alt
      text: Endpointy API
      link: /api
    - theme: alt
      text: GitHub
      link: https://github.com/KosteckHD/realmadryt

features:
  - title: Kompletny model
    details: Model obiektowy (JPA) i bazodanowy (PostgreSQL) z migracją Flyway oraz ograniczeniami integralności.
  - title: Konta użytkowników (REST)
    details: Publiczna rejestracja klienta i pełne operacje CRUD na kontach dostępne dla administratora.
  - title: Bezpieczeństwo
    details: Uwierzytelnianie sesyjne Spring Security, hasła BCrypt, ochrona CSRF oraz autoryzacja oparta na rolach.
---

## Aktualny kamień milowy M1

Aktualnie dokumentacja opisuje **wyłącznie funkcjonalność zrealizowaną w M1**. Elementy należące
do kolejnych etapów są oznaczone znacznikiem <Badge type="info" text="planowane: M2" />
lub <Badge type="info" text="planowane: M3" />.

| Obszar | Status | Szczegóły |
| --- | --- | --- |
| Model obiektowy i bazodanowy | <Badge type="tip" text="M1 — gotowe" /> | [Model](/model) · [Baza danych](/baza-danych) |
| Rejestracja użytkownika (REST) | <Badge type="tip" text="M1 — gotowe" /> | [Endpointy API](/api) |
| CRUD użytkownika | <Badge type="tip" text="M1 — gotowe" /> | [Endpointy API](/api) · [Klasy i metody](/klasy-i-metody) |
| Uwierzytelnianie i autoryzacja | <Badge type="tip" text="M1 — gotowe" /> | [Bezpieczeństwo](/bezpieczenstwo) |
| Rdzeń rezerwacji (wewnętrzny) | <Badge type="tip" text="M1 — gotowe" /> | [Rdzeń rezerwacji](/rezerwacje) |
| Publiczne API rezerwacji | <Badge type="info" text="planowane: M2" /> | — |
| Katalog filmów, sale, repertuar | <Badge type="info" text="planowane: M2" /> | — |
| Rekomendacje, statystyki, e-mail | <Badge type="info" text="planowane: M3" /> | — |
