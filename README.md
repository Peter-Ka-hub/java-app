# java-app

Aplikacja Spring Boot do zarządzania szkołami, użytkownikami, przedmiotami i ocenami.

## Uruchomienie lokalne

Wymagany jest JDK 25. Gradle Wrapper pobiera wersję Gradle używaną przez projekt.

```bash
./gradlew bootRun
curl http://localhost:8080/api/ping
```

Aplikacja korzysta z bazy H2 w pamięci. Przy starcie Liquibase tworzy schemat, a Hibernate sprawdza jego zgodność z mapowaniem JPA. Domyślna konfiguracja nie ustawia filtra kontekstów Liquibase, więc wykonują się też bazowe changesety z kontekstem `dev`.

Kontrakt HTTP znajduje się w [openapi.json](src/main/resources/openapi/openapi.json). Gradle generuje interfejsy i modele OpenAPI przed kompilacją. [test.http](test.http) zawiera sekwencję od utworzenia szkoły po usunięcie powiązanych zasobów.

## Moduły

| Moduł | Dane | Zależności biznesowe |
| --- | --- | --- |
| `school` | `school` | — |
| `user` | `app_user` | `SchoolApi` |
| `subject` | `subject`, `subject_students` | `UserApi` |
| `grade` | `grade` | `SubjectApi`, `UserApi` |

Moduły są wykrywane w bezpośrednich podpakietach `com.example.demo`. Inne moduły korzystają z publicznych kontraktów w pakietach bazowych. `api` udostępnia adapterom HTTP dwa nazwane interfejsy z wygenerowanymi typami, a `shared` zawiera wspólny wyjątek braku zasobu.

W `school` i `user` usługi aplikacyjne korzystają z własnych repozytoriów JPA. W `subject` i `grade` usługi korzystają z portów persystencji, a reguły i modele domenowe są niezależne od Springa. Powiązania między modułami przechowują UUID, a integralność wymuszają klucze obce istniejącego schematu.

## Testy i CI

```bash
./gradlew clean check bootJar
```

To samo polecenie wykonuje GitHub Actions na Java 25. Testy HTTP korzystają z rzeczywistej bazy H2 zainicjalizowanej przez Liquibase. Spring Modulith sprawdza wykryte moduły i ich zależności, a ArchUnit sprawdza zależności wewnątrz modułów.

## Zadania przed wdrożeniem produkcyjnym

- Przygotować profil PostgreSQL i zweryfikować inicjalizację nowej bazy oraz migrację istniejącej bazy przy docelowych kontekstach Liquibase.
- Wprowadzić uwierzytelnianie i autoryzację zasobów w obrębie szkoły. Sprawdzić izolację szkół w testach.
- Przenieść dane dostępowe do konfiguracji środowiska, wyłączyć konsolę H2 i ograniczyć dostęp do Actuatora poza profilem lokalnym. Zweryfikować logowanie danych osobowych.
