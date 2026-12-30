package com.iit.stages.api;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.iit.stages.security.ConnexionDeTest;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/** Teste l'API REST de bout en bout (controleur, service, base H2). Chaque test est annule a la fin. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@Import(ConnexionDeTest.class)
class RestApiTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired EntityManager em;

    private final LocalDate aujourdhui = LocalDate.now();

    // ---------- petits outils ----------
    private static Map<String, Object> map(Object... paires) {
        Map<String, Object> m = new LinkedHashMap<>(); // accepte les valeurs null, contrairement a Map.of
        for (int i = 0; i < paires.length; i += 2) m.put((String) paires[i], paires[i + 1]);
        return m;
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, Object corps) throws Exception {
        return mvc.perform(requete.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(corps)));
    }

    /** POST attendu en 201 ; renvoie l'id cree. */
    private long creer(String url, Object corps) throws Exception {
        String reponse = envoyer(post(url), corps).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(reponse).get("id").asLong();
    }

    private Map<String, Object> etudiant(String code) {
        return map("matricule", code, "nom", "Nom" + code, "prenom", "Prenom",
                "email", code + "@test.tn", "filiere", "ARSI");
    }

    private Map<String, Object> enseignant(String code) {
        return map("nom", "Prof" + code, "prenom", "Sami", "email", code + "@test.tn", "departement", "Info");
    }

    private Map<String, Object> entreprise(String nom) {
        return map("nom", nom, "secteur", "IT", "ville", "Sfax", "email", "rh@test.tn", "telephone", "74000000");
    }

    private Map<String, Object> stage(long etudiantId, long entrepriseId, LocalDate debut, LocalDate fin) {
        return map("sujet", "Sujet test", "description", "Desc", "dateDebut", debut.toString(),
                "dateFin", fin.toString(), "etudiantId", etudiantId, "entrepriseId", entrepriseId);
    }

    /** Un etudiant encadre, un autre sans stage, deux enseignants, un stage en cours. */
    private record Jeu(long prof, long autreProf, long eleve, long autreEleve, long entreprise, long stage) {}

    private Jeu jeu() throws Exception {
        long prof = creer("/api/enseignants", enseignant("P1"));
        long autreProf = creer("/api/enseignants", enseignant("P2"));
        long eleve = creer("/api/etudiants", etudiant("E1"));
        long autreEleve = creer("/api/etudiants", etudiant("E2"));
        long ent = creer("/api/entreprises", entreprise("TestSoft"));
        long st = creer("/api/stages", stage(eleve, ent, aujourdhui.minusDays(10), aujourdhui.plusDays(30)));
        envoyer(put("/api/etudiants/" + eleve + "/encadrant"), map("enseignantId", prof))
                .andExpect(status().isOk());
        return new Jeu(prof, autreProf, eleve, autreEleve, ent, st);
    }

    // ---------- CRUD ----------
    private void crud(String url, Map<String, Object> corps, String champ) throws Exception {
        long id = creer(url, corps);
        mvc.perform(get(url + "/" + id)).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id));
        mvc.perform(get(url)).andExpect(status().isOk()).andExpect(jsonPath("$[*].id", hasItem((int) id)));
        corps.put(champ, "Modifie");
        envoyer(put(url + "/" + id), corps).andExpect(status().isOk())
                .andExpect(jsonPath("$." + champ).value("Modifie"));
        mvc.perform(delete(url + "/" + id)).andExpect(status().isNoContent()).andExpect(content().string(""));
        mvc.perform(get(url + "/" + id)).andExpect(status().isNotFound()).andExpect(jsonPath("$.detail").exists());
        envoyer(put(url + "/" + id), corps).andExpect(status().isNotFound());
        mvc.perform(delete(url + "/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void crudEtudiants() throws Exception { crud("/api/etudiants", etudiant("C1"), "nom"); }

    @Test
    void crudEnseignants() throws Exception { crud("/api/enseignants", enseignant("C2"), "departement"); }

    @Test
    void crudEntreprises() throws Exception { crud("/api/entreprises", entreprise("CrudSA"), "ville"); }

    @Test
    void crudStages() throws Exception {
        long eleve = creer("/api/etudiants", etudiant("C3"));
        long ent = creer("/api/entreprises", entreprise("StageSA"));
        crud("/api/stages", stage(eleve, ent, aujourdhui, aujourdhui.plusDays(20)), "sujet");
    }

    @Test
    void stageRenvoieUnDtoAvecStatutEtNoms() throws Exception {
        Jeu j = jeu();
        mvc.perform(get("/api/stages/" + j.stage)).andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("EN_COURS"))
                .andExpect(jsonPath("$.etudiant").value("Prenom NomE1"))
                .andExpect(jsonPath("$.entreprise").value("TestSoft"))
                .andExpect(jsonPath("$.encadrant").value("Sami ProfP1"))
                .andExpect(jsonPath("$.dateDebut").value(aujourdhui.minusDays(10).toString()));
    }

    // ---------- erreurs ----------
    @Test
    void corpsInvalideDonne400AvecDetailLisible() throws Exception {
        envoyer(post("/api/etudiants"), map("matricule", "X", "nom", "", "prenom", "P", "email", "pas-un-email"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", allOf(containsString("nom : ne doit pas être vide"), containsString("email : "))));
        envoyer(post("/api/stages"), map("sujet", "S")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("dateDebut : ")));
    }

    @Test
    void doublonsDonnent409() throws Exception {
        creer("/api/etudiants", etudiant("D1"));
        Map<String, Object> memeEmail = etudiant("D2");
        memeEmail.put("email", "D1@test.tn");
        envoyer(post("/api/etudiants"), memeEmail).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("email")));
        creer("/api/enseignants", enseignant("D3"));
        envoyer(post("/api/enseignants"), enseignant("D3")).andExpect(status().isConflict());
    }

    @Test
    void stagesChevauchantsOuDatesInverseesDonnent409() throws Exception {
        Jeu j = jeu();
        envoyer(post("/api/stages"), stage(j.eleve, j.entreprise, aujourdhui, aujourdhui.plusDays(5)))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.detail", containsString("période")));
        envoyer(post("/api/stages"), stage(j.autreEleve, j.entreprise, aujourdhui, aujourdhui.minusDays(1)))
                .andExpect(status().isConflict());
        // modifier un stage ne doit pas entrer en conflit avec lui-meme
        envoyer(put("/api/stages/" + j.stage),
                stage(j.eleve, j.entreprise, aujourdhui.minusDays(10), aujourdhui.plusDays(40)))
                .andExpect(status().isOk());
    }

    @Test
    void suppressionsInterditesDonnent409() throws Exception {
        Jeu j = jeu();
        mvc.perform(delete("/api/enseignants/" + j.prof)).andExpect(status().isConflict());
        mvc.perform(delete("/api/etudiants/" + j.eleve)).andExpect(status().isConflict());
        mvc.perform(delete("/api/entreprises/" + j.entreprise)).andExpect(status().isConflict());
    }

    // ---------- affectation ----------
    @Test
    void affectationEtRetraitDeLEncadrant() throws Exception {
        Jeu j = jeu();
        mvc.perform(get("/api/enseignants/" + j.prof + "/etudiants"))
                .andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].encadrantId").value(j.prof));
        mvc.perform(get("/api/enseignants/" + j.prof + "/stages")).andExpect(jsonPath("$", hasSize(1)));
        envoyer(put("/api/etudiants/" + j.eleve + "/encadrant"), map("enseignantId", 999999))
                .andExpect(status().isNotFound());
        envoyer(put("/api/etudiants/" + j.eleve + "/encadrant"), map("enseignantId", null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.encadrantId", nullValue()))
                .andExpect(jsonPath("$.encadrant", nullValue()));
        mvc.perform(get("/api/enseignants/" + j.prof + "/stages/" + j.stage)).andExpect(status().isForbidden());
    }

    // ---------- controle d'acces ----------
    @Test
    void enseignantNonEncadrantDonne403() throws Exception {
        Jeu j = jeu();
        String autre = "/api/enseignants/" + j.autreProf;
        mvc.perform(get(autre + "/stages/" + j.stage)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail", containsString("encadrant")));
        envoyer(post(autre + "/stages/" + j.stage + "/observations"), map("contenu", "x"))
                .andExpect(status().isForbidden());
        long reunion = creer("/api/enseignants/" + j.prof + "/stages/" + j.stage + "/reunions",
                map("dateHeure", aujourdhui + "T10:00", "ordreDuJour", "Point"));
        mvc.perform(delete(autre + "/reunions/" + reunion)).andExpect(status().isForbidden());
        long etape = creer("/api/etudiants/" + j.eleve + "/stages/" + j.stage + "/etapes",
                map("titre", "A", "pourcentage", 10));
        envoyer(put(autre + "/etapes/" + etape), map("valider", true)).andExpect(status().isForbidden());
    }

    @Test
    void etudiantSurLeStageDUnAutreDonne403() throws Exception {
        Jeu j = jeu();
        String autre = "/api/etudiants/" + j.autreEleve + "/stages/" + j.stage;
        mvc.perform(get(autre)).andExpect(status().isForbidden());
        envoyer(post(autre + "/etapes"), map("titre", "A", "pourcentage", 10)).andExpect(status().isForbidden());
        envoyer(post(autre + "/livrables"), map("titre", "L", "lien", "https://exemple.tn"))
                .andExpect(status().isForbidden());
    }

    // ---------- suivi complet ----------
    @Test
    void parcoursDeSuiviComplet() throws Exception {
        Jeu j = jeu();
        String eleve = "/api/etudiants/" + j.eleve + "/stages/" + j.stage;
        String prof = "/api/enseignants/" + j.prof;

        // etape : declaree, puis validee ; l'avancement suit
        long etape = creer(eleve + "/etapes", map("titre", "Analyse", "travaux", "UML", "pourcentage", 40));
        mvc.perform(get(eleve)).andExpect(status().isOk())
                .andExpect(jsonPath("$.avancement").value(0))
                .andExpect(jsonPath("$.etapes[0].statut").value("DECLAREE"));
        envoyer(put(prof + "/etapes/" + etape), map("valider", true, "commentaire", "Bien"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.statut").value("VALIDEE"));
        envoyer(put(prof + "/etapes/" + etape), map("valider", false)).andExpect(status().isConflict());
        long refusee = creer(eleve + "/etapes", map("titre", "Code", "pourcentage", 90));
        envoyer(put(prof + "/etapes/" + refusee), map("valider", false))
                .andExpect(jsonPath("$.statut").value("REFUSEE"));

        // reunion : creation, modification, suppression
        long reunion = creer(prof + "/stages/" + j.stage + "/reunions",
                map("dateHeure", aujourdhui + "T10:00", "lieu", "B12", "ordreDuJour", "Point"));
        envoyer(put(prof + "/reunions/" + reunion), map("dateHeure", aujourdhui + "T11:30:00", "lieu", "B13",
                "ordreDuJour", "Point", "compteRendu", "Fait"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dateHeure").value(aujourdhui + "T11:30:00"))
                .andExpect(jsonPath("$.compteRendu").value("Fait"));

        creer(prof + "/stages/" + j.stage + "/observations",
                map("contenu", "Bon travail", "recommandation", "Continuer"));
        creer(eleve + "/livrables", map("titre", "Code", "lien", "https://github.com/x/y"));
        envoyer(post(eleve + "/livrables"), map("titre", "Piege", "lien", "javascript:alert(1)"))
                .andExpect(status().isConflict());

        mvc.perform(get(prof + "/stages/" + j.stage)).andExpect(status().isOk())
                .andExpect(jsonPath("$.stage.id").value(j.stage))
                .andExpect(jsonPath("$.avancement").value(40))
                .andExpect(jsonPath("$.etapes", hasSize(2)))
                .andExpect(jsonPath("$.reunions", hasSize(1)))
                .andExpect(jsonPath("$.observations[0].contenu").value("Bon travail"))
                .andExpect(jsonPath("$.livrables", hasSize(1)));

        mvc.perform(delete(prof + "/reunions/" + reunion)).andExpect(status().isNoContent());
        mvc.perform(delete(prof + "/reunions/" + reunion)).andExpect(status().isNotFound());
        mvc.perform(get(eleve)).andExpect(jsonPath("$.reunions", empty()));

        // supprimer le stage supprime aussi son suivi ; on recharge depuis la base comme en vrai
        em.flush();
        em.clear();
        mvc.perform(delete("/api/stages/" + j.stage)).andExpect(status().isNoContent());
        em.flush();
    }

    @Test
    void stageAVenirRefuseUneDeclaration() throws Exception {
        long eleve = creer("/api/etudiants", etudiant("F1"));
        long ent = creer("/api/entreprises", entreprise("Futur"));
        long st = creer("/api/stages", stage(eleve, ent, aujourdhui.plusDays(5), aujourdhui.plusDays(50)));
        envoyer(post("/api/etudiants/" + eleve + "/stages/" + st + "/etapes"), map("titre", "A", "pourcentage", 10))
                .andExpect(status().isConflict());
    }

    // ---------- statistiques ----------
    @Test
    void statistiques() throws Exception {
        Jeu j = jeu();
        creer("/api/etudiants/" + j.eleve + "/stages/" + j.stage + "/etapes", map("titre", "A", "pourcentage", 10));
        mvc.perform(get("/api/statistiques")).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalStages").value(1))
                .andExpect(jsonPath("$.parStatut.EN_COURS").value(1))
                .andExpect(jsonPath("$.parEntreprise.TestSoft").value(1))
                .andExpect(jsonPath("$.parEncadrant['Sami ProfP1']").value(1))
                .andExpect(jsonPath("$.etudiantsSansEncadrant").value(1))
                .andExpect(jsonPath("$.etapesEnAttente").value(1));
    }
}
