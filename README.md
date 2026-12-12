# java-app

Aplikacja Spring Boot do zarządzania szkołami, użytkownikami, przedmiotami i ocenami.

## Uruchomienie lokalne

Wymagane są JDK 25 oraz działający Docker z Compose. Gradle Wrapper pobiera wersję Gradle używaną przez projekt. Po poleceniu `read` wpisz hasło do lokalnej bazy i naciśnij Enter. Przy ponownym uruchomieniu użyj hasła zapisanego podczas inicjalizacji woluminu.

```bash
export POSTGRES_USER=java_app
read -rs POSTGRES_PASSWORD
export POSTGRES_PASSWORD
export JWT_SIGNING_KEY="$(openssl rand -base64 32)"
docker compose up -d --wait
SPRING_PROFILES_ACTIVE=dev ./gradlew bootRun
```

W drugim terminalu możesz sprawdzić, czy aplikacja odpowiada.

```bash
curl http://localhost:8080/api/ping
```

Compose uruchamia PostgreSQL 17 na `127.0.0.1`. Zmienne `POSTGRES_DB` i `POSTGRES_PORT` pozwalają zmienić domyślną nazwę `java_app` oraz port `5432`. Polecenie `docker compose down` zatrzymuje bazę i zachowuje dane w nazwanym woluminie.

## Profile Spring Boot

| Profil | Połączenie z PostgreSQL |
| --- | --- |
| `dev` | Baza z Compose. Wymaga `POSTGRES_USER` i `POSTGRES_PASSWORD`. |
| `test` | Testcontainers uruchamia bazę na losowym porcie i przekazuje dane połączenia do Spring Boot. Profil działa na ścieżce klas testów. |
| `prod` | Wymaga `DB_URL` (pełny URL JDBC), `DB_USERNAME` i `DB_PASSWORD`. |

Przy wdrożeniu ustaw `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` i `JWT_SIGNING_KEY` w środowisku procesu. Klucz JWT musi mieć co najmniej 32 losowe bajty zakodowane w Base64. Przechowuj go w konfiguracji sekretów i używaj tego samego klucza we wszystkich instancjach wdrożenia. Publiczny ruch do aplikacji powinien przechodzić przez HTTPS.

```bash
SPRING_PROFILES_ACTIVE=prod java -jar build/libs/demo-0.0.1-SNAPSHOT.jar
```

Liquibase stosuje ten sam podstawowy schemat we wszystkich profilach, a Hibernate sprawdza jego zgodność z mapowaniem JPA. Zmiana silnika bazy obejmuje inicjalizację schematu PostgreSQL. Przeniesienie rekordów z wcześniejszej instancji H2 wymaga osobnego eksportu i importu.

Kontrakt HTTP znajduje się w [openapi.json](src/main/resources/openapi/openapi.json). Gradle generuje interfejsy i modele OpenAPI przed kompilacją. [test.http](test.http) zawiera przykład logowania, odświeżania tokenu i operacji na zasobach szkoły. Profil `dev` udostępnia kontrakt pod `/openapi.json` i Swagger UI pod `/swagger-ui.html`.

## Pierwsze konto szkoły

Po pierwszym uruchomieniu aplikacji Liquibase utworzy schemat. Operacje tworzenia i usuwania szkół wykonuje operator bazy. Przykład dla lokalnej bazy z Compose:

```bash
export BOOTSTRAP_SCHOOL_ID="$(docker compose exec -T postgres psql -X -qAt \
  -U "$POSTGRES_USER" -d "${POSTGRES_DB:-java_app}" \
  -c "INSERT INTO school (id, name, address, date_of_construction, type)
      VALUES (gen_random_uuid(), 'School', 'School Street 1', '2000-09-01', 'PRIMARY')
      RETURNING id")"
export BOOTSTRAP_ADMIN_EMAIL=admin@example.org
read -rs BOOTSTRAP_ADMIN_PASSWORD
export BOOTSTRAP_ADMIN_PASSWORD
SPRING_PROFILES_ACTIVE=dev ./gradlew bootRun \
  --args='--spring.main.web-application-type=none --app.bootstrap.enabled=true'
unset BOOTSTRAP_ADMIN_PASSWORD
```

Dla istniejącej szkoły ustaw `BOOTSTRAP_SCHOOL_ID` na jej UUID. Procedura tworzy pierwszego administratora, a przy zgodnym adresie e-mail może aktywować istniejące konto `ADMIN` danej szkoły. Po zalogowaniu administrator ustawia hasła pozostałym kontom przez pole `password` w żądaniu tworzenia lub aktualizacji użytkownika. Hasło jest opcjonalne przy aktualizacji. Konta bez szkoły lub hasła pozostają nieaktywne.

## Uwierzytelnianie i dostęp

`POST /api/auth/login` przyjmuje e-mail i hasło. Do chronionych żądań dodaj nagłówek `Authorization: Bearer <accessToken>`. JWT jest ważny 10 minut. `POST /api/auth/refresh` przyjmuje `refreshToken` z ostatniej odpowiedzi i zwraca nową parę tokenów. Sesja odświeżania wygasa po 7 dniach, a ponowne użycie zużytego tokenu zamyka tę sesję. Zmiana hasła, roli lub e-maila unieważnia wydane tokeny konta.

| Obszar | ADMIN | TEACHER | STUDENT |
| --- | --- | --- | --- |
| Szkoła | Odczyt i edycja własnej | Odczyt własnej | Odczyt własnej |
| Użytkownicy | Zarządzanie kontami własnej szkoły | Odczyt własnego konta i uczniów ze swoich przedmiotów | Odczyt własnego konta |
| Przedmioty | Zarządzanie przedmiotami własnej szkoły | Odczyt prowadzonych przedmiotów i ich uczestników | Odczyt przedmiotów, na które jest zapisany, z własnym wpisem na liście |
| Oceny | Zarządzanie ocenami własnej szkoły | Zarządzanie ocenami na prowadzonych przedmiotach | Odczyt własnych ocen |
| Actuator | `GET /actuator/health` bez szczegółów | — | — |

`GET /api/ping` jest publiczny. API zwraca `401` przy braku ważnych danych uwierzytelniających, `403` przy niedozwolonej operacji i `404` dla zasobu spoza zakresu widoczności. Profile produkcyjne wyłączają Swagger UI. Dotychczasowe dane bez jednoznacznego powiązania ze szkołą pozostają w bazie i wymagają przypisania przez operatora, zanim pojawią się w REST.

W kliencie HTTP ustaw prywatne zmienne `adminEmail`, `adminPassword`, `teacherPassword` i `studentPassword`. W IntelliJ można użyć lokalnego pliku `http-client.private.env.json`.

## Moduły

| Moduł | Dane | Zależności biznesowe |
| --- | --- | --- |
| `school` | `school` | — |
| `user` | `app_user`, `auth_session`, `auth_refresh_token` | `SchoolApi` |
| `subject` | `subject`, `subject_students` | `SchoolApi`, `UserApi` |
| `grade` | `grade` | `SchoolApi`, `SubjectApi`, `UserApi` |

Moduły są wykrywane w bezpośrednich podpakietach `com.example.demo`. Inne moduły korzystają z publicznych kontraktów w pakietach bazowych. `api` udostępnia adapterom HTTP nazwane interfejsy z wygenerowanymi typami i wspólnym formatem błędów, a `shared` zawiera wspólny wyjątek braku zasobu.

W `school` i `user` usługi aplikacyjne korzystają z własnych repozytoriów JPA. W `subject` i `grade` usługi korzystają z portów persystencji, a reguły i modele domenowe są niezależne od Springa. Powiązania między modułami przechowują UUID, a integralność wymuszają klucze obce istniejącego schematu.

## Testy i CI

```bash
./gradlew clean build
```

To samo polecenie wykonuje GitHub Actions na Java 25. Testy integracyjne wymagają działającego Dockera. Testcontainers sam uruchamia PostgreSQL 17, więc wystarczy dostęp do Dockera i obrazu `postgres:17-alpine`. Testy sprawdzają inicjalizację oraz ponowne uruchomienie migracji, operacje HTTP, zapis przez JPA i egzekwowanie ograniczeń bazy. Spring Modulith i ArchUnit sprawdzają zależności architektoniczne.

Testy bezpieczeństwa używają rzeczywistych JWT i bazy PostgreSQL. Obejmują logowanie, rotację tokenów, rozdzielenie danych dwóch szkół oraz dostęp do Actuatora.
