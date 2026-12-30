# Etudiant 1: the SSR part (Mohammed Aziz Mtibaa)

## 1. My part in one minute

I built the **server-side rendering (SSR)** interface of the application with **Spring MVC** and **Thymeleaf**.
SSR means the server builds the complete HTML page and sends it to the browser. The browser only displays it.

My pages cover three actors:

- **Administrateur**: dashboard with statistics; list, create, edit, delete étudiants, enseignants, entreprises and stages; assign or remove an encadrant.
- **Enseignant encadrant**: sees assigned students and stages; manages réunions, observations and recommandations; validates or refuses étapes.
- **Etudiant stagiaire**: sees stage information and progress; declares progress (avancement); deposits livrable links; reads observations, réunions and results.

My controllers call the **services** only, never the repositories. Everyone logs in first (Spring Security, package `security`). A teacher or a student goes straight to their own space, and the id in the URL must be theirs.

## 2. My files

Paths start at `src/main/java/com/iit/stages/web/` unless another folder is written.

| File | Role |
|---|---|
| `HomeController.java` | `/`: dashboard with `Statistiques` |
| `EtudiantWebController.java` | CRUD of étudiants and affectation of the encadrant |
| `EnseignantWebController.java` | CRUD of enseignants |
| `EntrepriseWebController.java` | CRUD of entreprises |
| `StageWebController.java` | CRUD of stages |
| `EncadrantWebController.java` | Teacher space `/encadrant/...` |
| `StagiaireWebController.java` | Student space `/stagiaire/...` |
| `CompteWebController.java` | Login page, sign-up form, *Accès refusé* page |
| `Actions.java` | Runs an action and prepares the success or error flash message |
| `Recherche.java` | Text search for the lists: ignores case and accents |
| `WebExceptionHandler.java` | Friendly 404 and 403 pages |
| `form/*Form.java` | JavaBeans that receive form data, with Bean Validation |
| `src/main/resources/templates/fragments/layout.html` | Shared `head`, `nav` and flash messages |
| `src/main/resources/templates/fragments/suivi.html` | Pieces shared by teacher and student pages |
| `src/main/resources/templates/{etudiants,enseignants,entreprises,stages}/` | `liste.html` and `form.html` |
| `src/main/resources/templates/{encadrant,stagiaire}/` | `tableau.html`, `suivi.html` |
| `src/main/resources/templates/compte/` | `connexion.html`, `inscription.html` |
| `src/main/resources/templates/index.html`, `erreur.html` | Dashboard and error page |
| `src/main/resources/static/css/app.css` | Style, shared with the CSR page |
| `src/test/java/com/iit/stages/web/WebPagesTest.java` | Tests of the pages with MockMvc |

## 3. How it works, step by step

### 3.1 A GET request displays a page

The controller puts data in the `Model` and returns the name of a template.

```java
@GetMapping
public String liste(Model model) {
    model.addAttribute("enseignants", service.findAll());
    return "enseignants/liste";   // templates/enseignants/liste.html
}
```

Thymeleaf then fills the HTML:

```html
<tr th:each="p : ${enseignants}">
  <td th:text="${p.nomComplet}"></td>
```

`th:each` repeats the row. `th:text` writes the value and **escapes** it, so a name containing `<script>` is shown as text and not executed (protection against XSS). I never use `th:utext`.

### 3.2 Forms: a Form class, not the entity

```java
@NotBlank(message = "L'email est obligatoire") @Email(message = "Email invalide")
@Size(max = 255, message = "255 caractères maximum")
private String email;
```

The form is bound to `EnseignantForm`, not to the `Enseignant` entity. A user therefore cannot set fields that are not in the form, such as `id` (protection against **mass assignment**). `versEntite()` builds the entity, and `depuis(entity)` fills the form for editing.

In the template, `th:object` and `th:field` link the inputs to the form:

```html
<input type="text" th:field="*{nom}">
<p class="champ-erreur" th:if="${#fields.hasErrors('nom')}" th:errors="*{nom}"></p>
```

`th:field` generates `id`, `name` and `value`, so the typed value stays after an error.

### 3.3 Validation and business errors

```java
@PostMapping
public String creer(@Valid @ModelAttribute("form") EnseignantForm form, BindingResult result,
                    Model model, RedirectAttributes flash) {
    if (!result.hasErrors()) {
        try {
            service.create(form.versEntite());
            flash.addFlashAttribute("succes", "Enseignant ajouté");
            return "redirect:/enseignants";
        } catch (BusinessRuleException e) {
            result.reject("regle", e.getMessage()); // erreur globale, la saisie est conservée
        }
    }
    return formulaire(model, null);
}
```

- `@Valid` checks the annotations; errors go into `BindingResult`, which must come **right after** the form parameter.
- A **validation** error (empty name) is detected by the form. A **business** error (email already used) is detected by the service.
- In both cases I return the form page again, with the input kept.

### 3.4 Post/Redirect/Get and flash messages

After a successful POST I answer `redirect:/...`. The browser then makes a new GET. If the user presses F5, the form is **not** sent twice.

A **flash attribute** survives exactly one redirect. The fragment displays it:

```html
<p class="flash" th:if="${succes}" th:text="${succes}"></p>
<p class="flash erreur" th:if="${erreur}" th:text="${erreur}"></p>
```

For deletes and follow-up forms there is no form page to redisplay, so errors become a red flash message (`Actions.executer`):

```java
try {
    action.run();
    flash.addFlashAttribute("succes", succes);
} catch (BusinessRuleException e) {
    flash.addFlashAttribute("erreur", e.getMessage());
}
```

### 3.5 Every change is a POST

A GET must never modify data (a browser or a robot may follow links automatically). So delete is a small form:

```html
<form th:action="@{/enseignants/{id}/supprimer(id=${p.id})}" method="post"
      onsubmit="return confirm('Confirmer la suppression ?')">
```

### 3.6 Errors 404 and 403

```java
@ControllerAdvice(basePackages = "com.iit.stages.web")
public class WebExceptionHandler {
    @ExceptionHandler(AccesRefuseException.class)
    ModelAndView interdit(AccesRefuseException e) { return page(HttpStatus.FORBIDDEN, "Accès refusé", e); }
```

`basePackages` limits it to my pages. The REST API has its own handler that answers JSON.

### 3.7 `open-in-view=false`

The database session is closed **before** the template is rendered. The template cannot load a lazy relation at that moment. This works here because the relations I read (`stage.etudiant.encadrant`, `stage.entreprise`) are `@ManyToOne`, loaded eagerly, and the lists (réunions, étapes...) are loaded by the controller through `SuiviService`.

### 3.8 Search and filters in the lists

`/etudiants?q=reseaux&sansEncadrant=true` and `/stages?q=stock&statut=EN_COURS` filter the lists.

```java
model.addAttribute("stages", service.findAll().stream()
        .filter(s -> Recherche.correspond(q, s.getSujet(), s.getEtudiant().getNomComplet(),
                s.getEntreprise().getNom()))
        .filter(s -> statut == null || s.getStatut() == statut)
        .toList());
```

- The form uses **GET**, because a search changes nothing. The filter is in the URL, so it can be bookmarked or shared.
- `Recherche.correspond` ignores case and accents. **Every** word must appear in at least one field.
- `statut` is an enum: Spring converts the text of the URL. An empty value becomes `null` (all statuses).
- `statut` is computed from the dates and not stored, so it is not a column to query. I filter in memory, which is fine for small lists; for thousands of rows I would use a query with pagination.

## 4. One complete scenario: the teacher validates an étape

1. **Click.** On `/encadrant/1/stages/1` the teacher types a comment and clicks *Valider*. The template is:

   ```html
   <form th:if="${e.statut.name() == 'DECLAREE'}" th:action="${base + '/etapes/' + e.id}" method="post">
     <label>Commentaire <input type="text" name="commentaire" maxlength="255"></label>
     <button type="submit" name="valider" value="true">Valider</button>
     <button type="submit" name="valider" value="false" class="danger">Refuser</button>
   </form>
   ```

2. **Request.** `POST /encadrant/1/stages/1/etapes/2` with `valider=true&commentaire=...`.
3. **Controller.** Spring fills an `EvaluationForm` and validates it:

   ```java
   String succes = Boolean.TRUE.equals(form.getValider()) ? "Étape validée" : "Étape refusée";
   Actions.executer(flash, result, succes, () -> suivi.evaluerEtape(
           enseignantId, etapeId, form.getValider(), form.getCommentaire()));
   return SUIVI;
   ```

4. **Service** (`SuiviService.evaluerEtape`, in one transaction): loads the étape (404 if unknown), checks that teacher 1 is the encadrant of this stage (403 otherwise), checks that the status is still `DECLAREE` (business error otherwise), then calls `etape.evaluer(...)`.
5. **Database.** At commit, Hibernate sees that the managed entity changed and runs an `UPDATE` on `etape_progression`. No `save()` call is needed (dirty checking).
6. **Redirect.** The browser gets `302` to `/encadrant/1/stages/1` and makes a GET.
7. **Page.** The controller reloads the stage and lists; `avancement` is the largest percentage among **validated** étapes, so the progress bar moves. The message *Étape validée* is displayed once.

## 5. How my part connects to the two others

- **Youssef (Etudiant 3, domain and persistence)** wrote the entities, repositories and services. My controllers call those services. Business rules live there, so I do not repeat them; I only display their messages.
- **Firas (Etudiant 2, REST and CSR)** exposes the **same services** as a JSON API and draws the pages in JavaScript. Both interfaces therefore follow the same rules and see the same data.
- Shared points: the file `app.css`, the login, and a menu link in each interface to the other one (`/csr/index.html` locally, port 8081 with Docker).

| | SSR (mine) | CSR (Firas) |
|---|---|---|
| Who builds the HTML | the server (Thymeleaf) | the browser (JavaScript) |
| What travels | HTML pages | JSON |
| After an action | redirect and full page reload | the script redraws the view |

## 6. How to demo it

Run `mvn spring-boot:run`, then open `http://localhost:8080`. Demo data is created at startup when the database is empty. The demo accounts are at the end of `application.properties`. Steps 1 to 4 need the administrator account.

1. **Tableau de bord**: show the statistics.
2. **Enseignants → Ajouter**: submit an empty form (field errors), then add a teacher (green message).
3. Try to delete **Sami Trabelsi**: red message, because Sami supervises students.
4. **Etudiants**: assign an encadrant with the drop-down list and *Affecter*.
5. Log in as Youssef (`youssef@example.com`), **Suivi**: declare an avancement and deposit a livrable.
6. Log in as Sami Trabelsi (`sami.trabelsi@example.com`), **Suivi**: validate the étape, plan a réunion, add an observation.
7. Still as Sami, change the URL to `/encadrant/2`: page *Accès refusé* (403).
8. Click **Version CSR** to hand over to Firas.

Run my tests with `mvn test -Dtest=WebPagesTest`.

## 7. Likely teacher questions

**1. What is the difference between SSR and CSR?**
In SSR the server sends ready HTML. In CSR the server sends JSON and JavaScript builds the page in the browser.

**2. What is Post/Redirect/Get and why use it?**
A POST is answered with a redirect, then the browser does a GET. Refreshing the page does not repeat the action.

**3. What is a flash attribute?**
A value kept just long enough to be read after the redirect, then removed. I use it for success and error messages.

**4. Why Form classes instead of entities?**
To accept only the fields of the form (no mass assignment), and to keep web validation and date formats out of the entities.

**5. What is the difference between a validation error and a business error?**
Validation checks the input itself (required, email format, 0 to 100). A business rule needs the data (email already used, overlapping stages) and is checked by the service.

**6. Why are deletes POST and not GET?**
GET must not change data. A link could be followed automatically and delete something.

**7. How do you prevent a teacher from seeing another teacher's student?**
Two checks. `SecurityConfig` compares the id in the URL with the logged-in account. Then `SuiviService.stageEncadre` compares the encadrant of the stage with the teacher id and throws `AccesRefuseException`, shown as a 403 page.

**8. Is this real security?**
Yes. Spring Security checks the account, the role and the id in the URL before the controller runs. Passwords are hashed with BCrypt, and Thymeleaf adds a CSRF token to every form. Limits: no email confirmation, no password reset, no limit on login attempts.

**9. How do you protect against XSS?**
I display data with `th:text` and `th:value`, which escape HTML. For livrable links the service accepts only `http://` or `https://`, and the link has `rel="noopener"`.

**10. What does `@DateTimeFormat(iso = ...)` do?**
HTML date inputs send `2026-05-01` or `2026-05-01T10:00`. The annotation tells Spring how to convert this text to `LocalDate` or `LocalDateTime`.
