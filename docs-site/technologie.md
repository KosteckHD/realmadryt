# Technologie i narzędzia

## Wymagania projektowe

- **Java**
- **Gradle**
- **Spring Boot**

## Technologie użyte w projekcie

| Technologia | Wersja | Zastosowanie |
| --- | --- | --- |
| Java | 21 | Język programowania |
| Spring Boot | 4.2.0 | Szkielet aplikacji, autokonfiguracja, DI |
| Spring MVC (WebMVC) | zarz. przez Spring Boot | Warstwa REST, kontrolery |
| Spring Data JPA / Hibernate | zarz. przez Spring Boot | Mapowanie obiektowo-relacyjne, repozytoria |
| Spring Security | zarz. przez Spring Boot | Sesje, logowanie, role, CSRF |
| Bean Validation | zarz. przez Spring Boot | Walidacja danych wejściowych (DTO) |
| PostgreSQL | 17.7 | Relacyjna baza danych |
| Flyway | zarz. przez Spring Boot | Wersjonowane migracje schematu bazy |
| Gradle Wrapper | 9.1.0 | Budowanie projektu |
| Docker Compose | — | Lokalna baza PostgreSQL |
| JUnit | zarz. przez Spring Boot | Testy jednostkowe i integracyjne |
| Testcontainers | zarz. przez Spring Boot | Testy integracyjne na realnym PostgreSQL |

Wersje bibliotek zarządzanych są przejmowane z zarządzania zależnościami Spring Boot.

## Zależności (build.gradle)

```groovy
plugins {
    id 'java'
    id 'org.springframework.boot' version '4.2.0'
    id 'io.spring.dependency-management' version '1.1.7'
}

java { toolchain { languageVersion = JavaLanguageVersion.of(21) } }

dependencies {
    implementation 'org.springframework.boot:spring-boot-starter-webmvc'
    implementation 'org.springframework.boot:spring-boot-starter-data-jpa'
    implementation 'org.springframework.boot:spring-boot-starter-security'
    implementation 'org.springframework.boot:spring-boot-starter-validation'
    implementation 'org.springframework.boot:spring-boot-starter-flyway'
    runtimeOnly 'org.flywaydb:flyway-database-postgresql'
    runtimeOnly 'org.postgresql:postgresql'
    testImplementation 'org.springframework.boot:spring-boot-starter-test'
    testImplementation 'org.springframework.security:spring-security-test'
    testImplementation 'org.testcontainers:testcontainers-postgresql'
    testRuntimeOnly 'org.junit.platform:junit-platform-launcher'
}
```

## Narzędzia pracy zespołowej

- **Git + GitHub** — współpraca, przegląd kodu, Pull Requesty.
- **Praca na gałęziach** — każdy kamień milowy na osobnej gałęzi (`m1`, `m2`, `m3`),
  zakończony Pull Requestem do gałęzi głównej `main`.
- **Planowane:** CI (GitHub Actions) — automatyczny build i testy przy każdym pushu i PR.
