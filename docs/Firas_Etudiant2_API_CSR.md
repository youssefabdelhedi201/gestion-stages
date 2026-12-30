# Etudiant 2 — REST API and CSR client (Firas Bech)

## 1. My part in one minute

I built two things:

- a **REST API** (URLs under `/api`) that receives and returns **JSON**;
- a **CSR client** (Client-Side Rendering): one HTML page and one JavaScript file. The browser calls the API with `fetch` and builds the screen itself.

My code contains no business rules and never touches the database directly. The controllers call Youssef's **services**, and the rules live there.

## 2. My files

All Java paths start with `src/main/java/com/iit/stages/api/`.

| File | Role |
|---|---|
| `EtudiantRestController.java` | CRUD for students, assign or remove the encadrant |
| `EnseignantRestController.java` | CRUD for teachers |
| `EntrepriseRestController.java` | CRUD for companies |
| `StageRestController.java` | CRUD for internships, statistics |
| `EncadrantRestController.java` | Supervisor's space: students, stages, follow-up, réunions, observations, validating étapes |
| `StagiaireRestController.java` | Student's space: my stages, follow-up, declaring étapes, depositing livrables |
| `CompteRestController.java` | `GET /api/moi`: the logged-in account, its role and the CSRF token |
| `dto/Dtos.java` | All DTOs (records): what comes in (`...Request`) and what goes out (`...Dto`) |
| `ApiMapper.java` | Converts entity ↔ DTO |
| `SuiviAssembler.java` | Puts a whole follow-up in one JSON response |
| `ApiExceptionHandler.java` | Turns Java exceptions into HTTP status codes |
| `src/main/resources/static/csr/index.html` | The single page: menu, message area, empty `<div id="vue">` |
| `src/main/resources/static/csr/app.js` | All the client logic |
| `src/test/java/com/iit/stages/api/RestApiTest.java` | Tests of the API |

## 3. How it works, step by step

### SSR vs CSR

| | SSR (Aziz) | CSR (me) |
|---|---|---|
| Who builds the HTML | the server (Thymeleaf) | the browser (JavaScript) |
| What the server sends | a complete HTML page | JSON data |
| After a form | a new page is loaded | the page stays, only the content is redrawn |

Both use the same services, so both obey the same rules.

### A REST controller

```java
@RestController
@RequestMapping("/api/etudiants")
public class EtudiantRestController {
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EtudiantDto creer(@Valid @RequestBody EtudiantRequest r) {
        return ApiMapper.toDto(service.create(ApiMapper.toEntity(r)));
    }
```

- `@RestController`: the returned object is converted to JSON (no HTML template).
- `@RequestBody`: the JSON of the request becomes a Java object.
- `@Valid`: the constraints (`@NotBlank`, `@Email`...) are checked before the method runs.
- The URL names a **resource** and the HTTP method names the action: `GET` read, `POST` create, `PUT` replace, `DELETE` remove.

### Why DTOs

```java
public record EtudiantDto(Long id, String matricule, String nom, String prenom, String email, String filiere,
                          Long encadrantId, String encadrant) {}
```

- Entities are linked to each other (stage → étudiant → enseignant). A DTO contains only the fields the client needs, with ids and names instead of whole objects.
- The client cannot choose fields it should not choose: `EtudiantRequest` has no `id` and no `encadrant`.
- The database model can change without breaking the API.
- `open-in-view=false`: the database session is closed when JSON is written, so sending plain records is safe.

### Status codes

| Code | Meaning | Example in this project |
|---|---|---|
| 200 | OK | read or update |
| 201 | Created | `POST` that creates something |
| 204 | No content | `DELETE` succeeded |
| 400 | Bad request | empty name, invalid email |
| 403 | Forbidden | teacher who is not the encadrant, student on someone else's stage |
| 404 | Not found | unknown id |
| 409 | Conflict | duplicate email, overlapping stages, deleting a teacher who still supervises students |

The services throw exceptions and one class translates them:

```java
@ExceptionHandler(AccesRefuseException.class)
ProblemDetail interdit(AccesRefuseException e) { return probleme(HttpStatus.FORBIDDEN, e.getMessage()); }
```

The response is a **problem detail**:

```json
{"type":"about:blank","title":"Forbidden","status":403,
 "detail":"Vous n'êtes pas l'encadrant de ce stage","instance":"/api/enseignants/2/stages/1"}
```

For 400, `detail` lists the wrong fields, for example `nom : ne doit pas être vide`. The language of these messages follows the browser.

### fetch and async

All calls go through one function:

```js
async function api(url, method = 'GET', body) {
  const res = await fetch('/api' + url, {
    method,
    headers: body ? { 'Content-Type': 'application/json' } : {},
    body: body ? JSON.stringify(body) : undefined
  });
  const data = res.status === 204 ? null : await res.json().catch(() => null);
  if (!res.ok) throw new Error(data?.detail || 'Erreur ' + res.status);
  return data;
}
```

- `fetch` sends an HTTP request without reloading the page. It returns a **Promise**: the answer arrives later.
- `await` waits for that answer without freezing the browser. It is used inside an `async` function.
- `fetch` does **not** fail on 400 or 409, so we test `res.ok` ourselves and throw the server's `detail`.
- A 204 has no body, so we do not try to read JSON.
- `Promise.all` in `pageStages` starts three requests at the same time.

`executer(action)` runs an action, shows "Opération réussie" (or the error), then redraws the page.

### textContent rather than innerHTML

```js
function el(tag, attrs = {}, ...enfants) {
  const n = document.createElement(tag);
  ...
  n.append(...enfants.filter(e => e !== null && e !== undefined));
```

`append` with a string creates a **text node**, which behaves like `textContent`. If a student types `<img src=x onerror=alert(1)>` as a subject, it is displayed as text. With `innerHTML` the browser would read it as HTML and run the script: an **XSS** attack.

Links are a separate risk (`javascript:...`), so the service accepts only `http://` or `https://` for a livrable.

### Navigation

The menu links change only the **hash** (`#etudiants`, `#stages`...). The `hashchange` event calls `afficher()`, which picks the right function. No page is reloaded.

## 4. One complete scenario: the student declares an étape, from click to database and back

1. In **Espace étudiant**, I choose my name, click **Suivi**, fill **Déclarer un avancement** and click **Enregistrer**.
2. `formulaire` stops the normal submit (`e.preventDefault()`), reads the fields with `FormData` and turns empty strings into `null`.
3. `api('/etudiants/1/stages/1/etapes', 'POST', d)` sends:

```http
POST /api/etudiants/1/stages/1/etapes
Content-Type: application/json

{"titre":"Tests","travaux":"Tests de l'API","pourcentage":"60"}
```

4. `StagiaireRestController.declarer` receives it. Jackson builds an `EtapeRequest` (the text `"60"` becomes the number 60) and `@Valid` checks it.
5. `SuiviService.declarerAvancement` checks that the stage is mine (else 403) and that it has started (else 409), then saves an `EtapeProgression` with status `DECLAREE`.
6. Hibernate runs an `INSERT`.
7. `ApiMapper.toDto` builds an `EtapeDto`, returned as JSON with status **201**.
8. `executer` shows the success message and calls `afficher()`, which reads the follow-up again (`GET .../stages/1`) and redraws the tables.
9. The avancement does not change yet. It is the highest percentage among **validated** étapes, so the encadrant must click **Valider** (`PUT /api/enseignants/1/etapes/{id}` with `{"valider":true}`).

## 5. How my part connects to the two others

- **Youssef (domain, persistence)**: my controllers call `EtudiantService`, `StageService`, `SuiviService`, etc. I never call a repository. Ownership rules are in `SuiviService`, so they also protect Aziz's pages.
- **Aziz (SSR)**: a second interface on the same services and the same database. A student added in my CSR client appears in his pages. The CSS file `/css/app.css` is shared, and the menu link **Version SSR** goes back to them.

Everyone logs in first (Spring Security). At startup the client reads `GET /api/moi`: the role decides which screens are shown, and the CSRF token is sent in the `X-CSRF-TOKEN` header with every change. Without a login the API answers **401**; with the wrong account, **403**.

With Docker the client has its own container (`docker/csr/`): nginx serves the page on port 8081 and forwards `/api` and the login to the `app` container. The browser sees one origin, so there is no CORS to configure.

## 6. How to demo it

1. Start the application (`mvn spring-boot:run`) and open `http://localhost:8080/csr/index.html` (the full file name is needed), or start Docker and open `http://localhost:8081`. Log in as the administrator (accounts at the end of `application.properties`).
2. Press **F12**, open the **Network** tab, select the **Fetch/XHR** filter.
3. Click **Étudiants**: two `GET` requests appear (`etudiants`, `enseignants`). Click one and show **Headers** (method, status) and **Response** (the JSON).
4. Add a student: show the `POST`, its **Payload** and the status **201**. The page did not reload.
5. Add the same student again: status **409** and the red message.
6. Delete that new student: status **204**, empty response.
7. Log in as Youssef (`youssef@example.com`), open **Suivi**, declare an étape.
8. Log in as Sami Trabelsi (`sami.trabelsi@example.com`), open **Suivi**, validate it, and show the avancement changing.
9. Still as Sami, show a 403 by typing `/api/enseignants/2/stages/1` after the host in the address bar (that space belongs to Leila).

Without a browser: `curl -i http://localhost:8080/api/statistiques` answers **401**, because it is not logged in.

Tests: `mvn test` (the API tests use `MockMvc`: they send fake HTTP requests without starting a server, and each test is rolled back).

## 7. Likely teacher questions

**1. What is REST?**
A style of API: resources identified by URLs, standard HTTP methods, standard status codes, and no session state kept on the server. Our login uses a session, so our API is not strictly stateless; a JWT would make it so.

**2. Difference between `POST` and `PUT`?**
`POST` creates a new resource (201). `PUT` replaces an existing one; sending it twice gives the same result (idempotent).

**3. Difference between `@Controller` and `@RestController`?**
`@Controller` usually returns the name of an HTML view. `@RestController` writes the returned object directly in the response, as JSON.

**4. Why not return the entities?**
To control exactly what is exposed and accepted, to avoid loops and lazy loading problems, and to keep the API independent from the database.

**5. Where is validation done?**
Format rules are annotations on the request records, checked by `@Valid` (400). Business rules are in the services (409 or 403). The browser check is only comfort; the server never trusts the client.

**6. What happens if the server returns an error?**
`api()` throws an `Error` with the `detail` text, and `executer` shows it in the red message area.

**7. What is `async`/`await`?**
A readable way to use Promises: the code waits for the network answer while the browser stays responsive.

**8. How do you protect against XSS?**
We never use `innerHTML`; all values are inserted as text nodes. Livrable links must start with `http`.

**9. Why are CORS settings not needed?**
The HTML page and the API come from the same server and port (same origin).

**10. What are the limits of your part?**
No authentication and no pagination: every list is loaded completely. After each action the client also reloads the whole view, which is simple but sends more requests than necessary.
