# gestion-stages

Internship management and student follow-up ("Gestion des stages et du suivi des étudiants"), IIT 3 ARSI mini-project.
An administrator manages students, teachers, companies and internships and assigns a supervising teacher. The teacher plans meetings, writes observations and validates progress steps. The student declares progress and submits deliverables.

Java 21, Spring Boot 3.5, Spring Data JPA, Thymeleaf, plain JavaScript, PostgreSQL or H2.

**Login.** Spring Security protects every page and the REST API. There are three roles: `ADMIN` (dashboard, students, teachers, companies, internships), `ENSEIGNANT` and `ETUDIANT` (their own space only: the id in the URL must be the one of the logged-in account). Sign-up only works with the email of a student or teacher already added by the administrator, and that email decides the role. Passwords are hashed with BCrypt. The first administrator and two demo accounts are created at startup from the `app.*` lines of `application.properties`; set `ADMIN_EMAIL`, `ADMIN_PASSWORD` and `DEMO_PASSWORD` outside a demo. Known limits: no email confirmation, no password reset, no limit on login attempts.

## Architecture

```
 Browser                          Browser
    | HTML pages (SSR)               | JSON (CSR)
    v                                v
 web (MVC + Thymeleaf)            api (REST + DTOs)
    \                                /
     +------> domain.service <------+      business rules, transactions
                    |
              domain.repository             Spring Data JPA
                    |
              domain.entity                 JPA / Hibernate
                    |
          PostgreSQL (Docker) or H2 (local)
```

`web` and `api` call services only, never repositories.

## Packages and owners

| Package / folder | Content | Owner |
|---|---|---|
| `com.iit.stages.domain` | entities, repositories, services, exceptions, demo data | Youssef Abdelhedi (Étudiant 3) |
| `com.iit.stages.security` | login, roles, access rules by URL | team |
| `com.iit.stages.web`, `templates/`, `static/css/` | server-side rendered pages | Mohammed Aziz Mtibaa (Étudiant 1) |
| `com.iit.stages.api`, `static/csr/` | REST API and JavaScript client | Firas Bech (Étudiant 2) |

## JPA model

```
Enseignant 1 ----- * Etudiant 1 ----- * Stage * ----- 1 Entreprise
           encadrant                    |
                                        +--< Reunion
                                        +--< Observation
                                        +--< EtapeProgression
                                        +--< Livrable
```

- `Personne` is a `@MappedSuperclass` (id, nom, prenom, email) shared by `Etudiant` and `Enseignant`.
- The four follow-up entities are a composition: `cascade = ALL, orphanRemoval = true`, deleted with their `Stage`.
- Enum `StatutEtape` is stored as text. `StatutStage` is not stored: it is computed from the dates.
- Unique: student email and matricule, teacher email, company name.

## Business rules

- No duplicate student email or matricule, teacher email, or company name (company name ignores case).
- Cannot delete a teacher who supervises students, or a student or company that has internships.
- An internship ends on or after its start date; two internships of one student cannot share a day.
- Only the supervising teacher can plan meetings, add observations and evaluate steps.
- A student acts only on their own internship, and cannot declare progress before it starts.
- Progress percentage is 0 to 100. A step is evaluated once (validated or refused).
- Progress of an internship = highest percentage among validated steps.
- A deliverable link must start with `http://` or `https://`.

## Run with Docker (PostgreSQL)

```
docker compose up --build
```

Three containers start:

| Container | Contains | Port |
|---|---|---|
| `app` | Spring Boot: SSR pages and REST API | http://localhost:8080 |
| `csr` | nginx: the JavaScript client, forwards `/api` and the login to `app` (`docker/csr/`) | http://localhost:8081 |
| `db` | PostgreSQL 16 | not published |

Wait about 15 seconds after the start before opening a page. Data is kept in the `db-data` volume; `docker compose down -v` erases it.

## Run without Docker (H2, in memory)

Needs JDK 21 and Maven.

```
mvn spring-boot:run
```

Open http://localhost:8080 (SSR) or http://localhost:8080/csr/index.html (CSR). Data is lost when the application stops. H2 console: http://localhost:8080/h2-console (JDBC URL `jdbc:h2:mem:stages`, user `sa`, empty password).

In both cases demo data is inserted when the database has no teacher. The database can be changed with `DB_URL`, `DB_USER`, `DB_PASSWORD`.

## Tests

```
mvn test
```

Tests run on H2 without demo data. `domain/RepositoryTest` covers mappings, constraints, queries and cascade; `domain/ServiceTest` covers the business rules; the `api` tests cover the REST layer.

## Pages (SSR)

| URL | Page |
|---|---|
| `/` | dashboard with statistics |
| `/etudiants`, `/enseignants`, `/entreprises`, `/stages` | administration |
| `/encadrant`, `/encadrant/{enseignantId}`, `/encadrant/{enseignantId}/stages/{stageId}` | teacher |
| `/stagiaire`, `/stagiaire/{etudiantId}`, `/stagiaire/{etudiantId}/stages/{stageId}` | student |

## REST endpoints

| Method | URL | Action |
|---|---|---|
| GET, POST | `/api/etudiants` | list, create students |
| GET, PUT, DELETE | `/api/etudiants/{id}` | read, update, delete |
| PUT | `/api/etudiants/{id}/encadrant` | assign (`enseignantId`) or remove (`null`) the supervisor |
| GET, POST | `/api/enseignants` | list, create teachers |
| GET, PUT, DELETE | `/api/enseignants/{id}` | read, update, delete |
| GET, POST | `/api/entreprises` | list, create companies |
| GET, PUT, DELETE | `/api/entreprises/{id}` | read, update, delete |
| GET, POST | `/api/stages` | list, create internships |
| GET, PUT, DELETE | `/api/stages/{id}` | read, update, delete |
| GET | `/api/statistiques` | statistics |
| GET | `/api/enseignants/{enseignantId}/etudiants` | supervised students |
| GET | `/api/enseignants/{enseignantId}/stages` | supervised internships |
| GET | `/api/enseignants/{enseignantId}/stages/{stageId}` | full follow-up |
| POST | `/api/enseignants/{enseignantId}/stages/{stageId}/reunions` | plan a meeting |
| PUT, DELETE | `/api/enseignants/{enseignantId}/reunions/{reunionId}` | update, delete a meeting |
| POST | `/api/enseignants/{enseignantId}/stages/{stageId}/observations` | add an observation |
| PUT | `/api/enseignants/{enseignantId}/etapes/{etapeId}` | validate or refuse a step |
| GET | `/api/etudiants/{etudiantId}/stages` | my internships |
| GET | `/api/etudiants/{etudiantId}/stages/{stageId}` | full follow-up |
| POST | `/api/etudiants/{etudiantId}/stages/{stageId}/etapes` | declare progress |
| POST | `/api/etudiants/{etudiantId}/stages/{stageId}/livrables` | submit a deliverable |

Errors are "problem detail" JSON: 400 invalid input, 403 wrong person, 404 not found, 409 business rule or data conflict.

## Explanations

- [Étudiant 1: SSR](docs/Aziz_Etudiant1_SSR.md)
- [Étudiant 2: REST and CSR](docs/Firas_Etudiant2_API_CSR.md)
- [Étudiant 3: domain, persistence, Docker](docs/Youssef_Etudiant3_Metier.md)
- [Rapport d'architecture (PDF)](docs/Rapport_Architecture_Gestion_Stages.pdf)

## Suggested Git split

Each student pushes their own part, from their own account, on their own branch, then opens a Pull Request that a teammate reviews.

1. Youssef, branch `metier`: `pom.xml`, `.gitignore`, `.dockerignore`, `StagesApplication`, `application.properties`, `domain/`, domain tests, `Dockerfile`, `docker-compose.yml`, `README.md`, the Étudiant 3 doc. Merge this first: the others depend on it.
2. Firas, branch `api-csr`: `api/`, `static/csr/`, API tests, the Étudiant 2 doc.
3. Aziz, branch `ssr`: `web/`, `templates/`, `static/css/`, web tests, the Étudiant 1 doc.
