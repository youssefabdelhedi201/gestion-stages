# Youssef Abdelhedi, Étudiant 3: domain, persistence, Docker

## 1. My part in one minute

I built the **métier** and **persistance** layer. It holds the data (entities), reads and writes it (repositories) and applies the rules (services). The SSR pages and the REST API both call my services, so a rule is written once and is true everywhere. I also wrote the persistence and service tests, the Dockerfile and `docker-compose.yml`, which starts PostgreSQL and the application together.

## 2. My files

All Java paths are under `src/main/java/com/iit/stages/`.

| File | Role |
|---|---|
| `domain/entity/Personne` | common fields of students and teachers (`@MappedSuperclass`) |
| `domain/entity/Etudiant`, `Enseignant`, `Entreprise` | the people and the companies |
| `domain/entity/Stage` | the internship, centre of the model |
| `domain/entity/Reunion`, `Observation`, `EtapeProgression`, `Livrable` | follow-up of an internship |
| `domain/entity/Utilisateur`, `Role` | login account (hashed password) and its role |
| `domain/entity/StatutEtape`, `StatutStage` | enums |
| `domain/repository/*Repository` | database access (Spring Data JPA) |
| `domain/service/EtudiantService`, `EnseignantService`, `EntrepriseService`, `StageService` | management rules |
| `domain/service/CompteService` | sign-up, first administrator, password hashing |
| `domain/service/SuiviService` | follow-up rules and ownership checks |
| `domain/service/StatistiqueService`, `Statistiques`, `StageData` | dashboard numbers and data objects |
| `domain/exception/*` | `NotFoundException`, `BusinessRuleException`, `AccesRefuseException` |
| `domain/config/DataSeeder` | demo data (not loaded with the `test` profile) |
| `src/main/resources/application.properties` | database configuration |
| `src/test/java/com/iit/stages/domain/RepositoryTest`, `ServiceTest` | my tests |
| `Dockerfile`, `docker/csr/`, `docker-compose.yml` | deployment |

## 3. How it works, step by step

### Step 1: entities become tables

`@Entity` tells Hibernate to create a table for the class. `spring.jpa.hibernate.ddl-auto=update` creates or completes the tables at startup.

```java
@MappedSuperclass
public abstract class Personne {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
```

`@MappedSuperclass` means: no `personne` table; `etudiant` and `enseignant` each get these columns. The database generates the id.

### Step 2: relations

```java
@ManyToOne(optional = false)
@JoinColumn(name = "etudiant_id")
private Etudiant etudiant;

@OneToMany(mappedBy = "stage", cascade = CascadeType.ALL, orphanRemoval = true)
private List<Reunion> reunions = new ArrayList<>();
```

- `@ManyToOne`: many internships can belong to one student. The foreign key `etudiant_id` is in the `stage` table.
- `mappedBy = "stage"`: the other side (`Reunion.stage`) owns the foreign key.
- `cascade` and `orphanRemoval`: a meeting has no meaning without its internship, so deleting the internship deletes it. This is **composition**.
- The `@ManyToOne` relations are eager (default). The lists are lazy and have no getter: they exist for the cascade. To read them we call the repositories.

### Step 3: enum and computed status

```java
@Enumerated(EnumType.STRING)
@Column(nullable = false)
private StatutEtape statut = StatutEtape.DECLAREE;
```

The column contains the text `DECLAREE`, not a number, so adding or reordering values does not corrupt old rows. The status of an internship is not stored at all:

```java
if (today.isBefore(dateDebut)) return StatutStage.A_VENIR;
if (today.isAfter(dateFin)) return StatutStage.TERMINE;
return StatutStage.EN_COURS;
```

A stored status would become wrong as days pass.

### Step 4: repositories

A repository is an interface; Spring writes the code. `existsByEmail` is generated from the method name. When a name is not enough, I write **JPQL**:

```java
@Query("""
        select count(s) > 0 from Stage s
        where s.etudiant.id = :etudiantId and s.id <> :stageIgnore
          and s.dateDebut <= :fin and s.dateFin >= :debut""")
boolean chevauche(Long etudiantId, LocalDate debut, LocalDate fin, Long stageIgnore);
```

Two periods overlap when each one starts before the other ends. `stageIgnore` excludes the internship being modified, otherwise it would overlap itself. At creation we pass `0`, which is no real id.

### Step 5: services and transactions

```java
@Service
@Transactional(readOnly = true)
public class StageService {
```

Each method runs in a transaction: all or nothing. The class is read-only; methods that write have their own `@Transactional`. A `RuntimeException` causes a rollback.

```java
if (data.dateFin().isBefore(data.dateDebut())) {
    throw new BusinessRuleException("La date de fin doit suivre la date de début");
}
```

In `update` methods there is no `save`: the entity is **managed**, so Hibernate detects the change (dirty checking) and sends the `UPDATE` at commit.

### Step 6: who is allowed

Spring Security (`security/SecurityConfig`) first checks the account, its role and the id in the URL. The service then checks ownership of the internship:

```java
Enseignant encadrant = stage.getEtudiant().getEncadrant();
if (encadrant == null || !encadrant.getId().equals(enseignantId)) {
    throw new AccesRefuseException("Vous n'êtes pas l'encadrant de ce stage");
}
```

`stageDe` does the same for the student. The check is in the service, so hiding a button is not the only protection. Spring Security proves who the user is; the service decides what they may do with this internship.

### Step 7: safe links

```java
if (!lien.matches("(?i)^https?://\\S+$")) throw new BusinessRuleException("Le lien doit commencer par http:// ou https://");
```

A link such as `javascript:...` would run code when clicked in a page (XSS). Only `http` and `https` are accepted.

### Step 8: tests

`@DataJpaTest` starts only JPA with an H2 database, and each test is rolled back. `ServiceTest` adds the services with `@Import`. `RepositoryTest` checks mappings, unique constraints, queries, cascade and the enum stored as text. `ServiceTest` checks every rule, including the refusals. `em.flush()` sends the SQL now; `em.clear()` empties Hibernate's cache so the next read really comes from the database.

### Step 9: Docker

The `Dockerfile` is **multi-stage**: the first stage has Maven and builds `gestion-stages-1.0.0.jar`; the final image contains only a Java 21 runtime and the jar, and runs as the non-root user `app`.

In `docker-compose.yml`, service `db` is PostgreSQL 16 with a **volume** (data survives a restart) and a **healthcheck** (`pg_isready`). Service `app` waits with `depends_on: condition: service_healthy`, and receives `DB_URL`, `DB_USER`, `DB_PASSWORD`: Service `csr` is nginx with the JavaScript client, on port 8081.

```properties
spring.datasource.url=${DB_URL:jdbc:h2:mem:stages;DB_CLOSE_DELAY=-1}
```

This means: use `DB_URL` if it exists, otherwise H2. The same code works in both places.

## 4. One scenario from click to database and back

The teacher Sami validates a progress step in the CSR client.

1. Sami logs in, clicks **Suivi**, then **Valider** and types a comment.
2. `app.js` sends `PUT /api/enseignants/1/etapes/2` with `{"valider": true, "commentaire": "Ok"}`.
3. `EncadrantRestController.evaluer` (Firas) checks the input and calls `suivi.evaluerEtape(1, 2, true, "Ok")`.
4. A transaction starts. `etapes.findById(2)` runs a `SELECT`.
5. `stageEncadre` checks that Sami supervises this student, otherwise `AccesRefuseException` (HTTP 403).
6. The step must still be `DECLAREE`, otherwise `BusinessRuleException` (HTTP 409).

```java
if (etape.getStatut() != StatutEtape.DECLAREE) throw new BusinessRuleException("Cette étape est déjà évaluée");
etape.evaluer(valider ? StatutEtape.VALIDEE : StatutEtape.REFUSEE, commentaire);
```

7. At commit Hibernate sends `UPDATE etape_progression SET statut='VALIDEE', commentaire='Ok' ...`. No `save` call.
8. The controller converts the entity into an `EtapeDto` (JSON).
9. The browser reloads the follow-up. `avancement` now takes this step into account:

```java
return etapes(stageId).stream()
        .filter(e -> e.getStatut() == StatutEtape.VALIDEE)
        .mapToInt(EtapeProgression::getPourcentage).max().orElse(0);
```

With the demo data, the progress goes from 20 % to 40 %.

## 5. How my part connects to the two others

- **Aziz (SSR)** and **Firas (REST + CSR)** call my services, never my repositories.
- Creating or modifying an internship takes a `StageData` record; the statistics come back as a `Statistiques` record.
- My three exceptions are translated by their layers. In the API (`ApiExceptionHandler`): `NotFoundException` 404, `AccesRefuseException` 403, `BusinessRuleException` 409.
- `spring.jpa.open-in-view=false`: the database session is closed after the service. This works because the relations they display are eager and lists are loaded through service methods.

## 6. How to demo it

1. Run `docker compose up --build` (or `mvn spring-boot:run` without Docker) and open http://localhost:8081 (without Docker: http://localhost:8080/csr/index.html). Log in as the administrator (accounts at the end of `application.properties`).
2. **Statistiques**: show the numbers computed by `StatistiqueService`.
3. **Entreprises**: try to delete SoftSfax. It is refused because it has an internship.
4. **Stages**: add a second internship for Youssef on the same dates. The overlap is refused.
5. Log in as Youssef and submit a deliverable with the link `ftp://test`. It is refused.
6. Log in as Sami, validate "Conception UML" and show that progress becomes 40 %. Sign up as Leila (`leila.gharbi@example.com`) and show that no internship is listed.
7. Run `mvn test` and show `RepositoryTest` and `ServiceTest`.
8. With Docker: `docker compose down`, then `up` again: the data is still there (volume).

## 7. Likely teacher questions

**1. Why separate entities, repositories and services?**
Each has one job: data, database access, rules. SSR and REST share the same rules.

**2. What does `@Transactional` do?**
The method succeeds completely or is rolled back. `readOnly = true` marks reading methods.

**3. There is no `save` in `update`. How is the change written?**
The entity loaded inside the transaction is managed. Hibernate compares it at commit and sends the `UPDATE` (dirty checking).

**4. Difference between lazy and eager?**
Eager loads the relation with the object; lazy loads it only when used. Our `@ManyToOne` are eager, the lists lazy. Eager can cause extra queries (N+1); it is acceptable at this size, and `join fetch` would be the improvement.

**5. What are `cascade` and `orphanRemoval`?**
Cascade applies an operation on the parent to its children, so deleting an internship deletes its follow-up. Orphan removal deletes a child removed from the parent's list.

**6. Why `EnumType.STRING`?**
With `ORDINAL` the database stores positions; reordering the enum would change the meaning of old rows.

**7. How do you prevent two internships at the same time?**
The query `chevauche`: start of one <= end of the other, both ways. Two requests at exactly the same moment could still both pass; a database constraint or lock would be needed.

**8. Is the application secure?**
Yes. Spring Security asks for a login, checks the role and compares the id in the URL with the account. Passwords are hashed with BCrypt and changes need a CSRF token. The services check ownership, and only `http`/`https` links are accepted. Limits: no email confirmation, no password reset, no limit on login attempts.

**9. Why check uniqueness in the service if the database has a unique constraint?**
The service gives a clear message; the constraint is the final guarantee.

**10. Why a multi-stage Dockerfile and a healthcheck?**
The final image is smaller, without Maven or sources. The healthcheck makes the application start only when PostgreSQL accepts connections, not just when its container exists.
