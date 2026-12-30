package com.iit.stages.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.iit.stages.domain.entity.*;
import com.iit.stages.domain.service.*;
import com.iit.stages.security.ConnexionDeTest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@Import(ConnexionDeTest.class)
class WebPagesTest {
    @Autowired MockMvc mvc;
    @Autowired EnseignantService enseignants;
    @Autowired EtudiantService etudiants;
    @Autowired EntrepriseService entreprises;
    @Autowired StageService stages;
    @Autowired SuiviService suivi;

    Enseignant prof;
    Enseignant autre;
    Etudiant etudiant;
    Entreprise entreprise;
    Stage stage;
    EtapeProgression etape;

    @BeforeEach
    void donnees() {
        prof = enseignants.create(new Enseignant("Webprof", "Nadia", "web.nadia@example.com", "Informatique"));
        autre = enseignants.create(new Enseignant("Webautre", "Karim", "web.karim@example.com", "Réseaux"));
        etudiant = etudiants.create(new Etudiant("WEB001", "Webetu", "Ines", "web.ines@example.com", "ARSI"));
        etudiants.affecterEncadrant(etudiant.getId(), prof.getId());
        entreprise = entreprises.create(new Entreprise("WebCorp", "Logiciel", "Sfax", "rh@webcorp.example.com", "74000001"));
        stage = stages.create(new StageData("Sujet web de test", "Description", LocalDate.now().minusDays(10),
                LocalDate.now().plusDays(30), etudiant.getId(), entreprise.getId()));
        suivi.planifierReunion(prof.getId(), stage.getId(), LocalDateTime.of(2030, 1, 15, 10, 30), "B12", "Kickoff web");
        suivi.ajouterObservation(prof.getId(), stage.getId(), "Observation web", "Recommandation web");
        etape = suivi.declarerAvancement(etudiant.getId(), stage.getId(), "Étape web", "Travaux", 30);
        suivi.deposerLivrable(etudiant.getId(), stage.getId(), "Livrable web", "https://example.com/depot", "Code");
    }

    private void page(String url, String attendu) throws Exception {
        mvc.perform(get(url)).andExpect(status().isOk()).andExpect(content().string(containsString(attendu)));
    }

    @Test
    void toutesLesPagesGetRepondent() throws Exception {
        page("/", "WebCorp");
        page("/etudiants", "WEB001");
        page("/etudiants/nouveau", "name=\"matricule\"");
        page("/etudiants/" + etudiant.getId() + "/modifier", "WEB001");
        page("/enseignants", "Webprof");
        page("/enseignants/nouveau", "name=\"departement\"");
        page("/enseignants/" + prof.getId() + "/modifier", "web.nadia@example.com");
        page("/entreprises", "WebCorp");
        page("/entreprises/nouveau", "name=\"secteur\"");
        page("/entreprises/" + entreprise.getId() + "/modifier", "74000001");
        page("/stages", "Sujet web de test");
        page("/stages/nouveau", "WebCorp");
        page("/stages/" + stage.getId() + "/modifier", "value=\"" + stage.getDateDebut() + "\"");
        page("/encadrant/" + prof.getId(), "Sujet web de test");
        page("/encadrant/" + prof.getId() + "/stages/" + stage.getId(), "value=\"2030-01-15T10:30\"");
        page("/stagiaire/" + etudiant.getId(), "Sujet web de test");
        page("/stagiaire/" + etudiant.getId() + "/stages/" + stage.getId(), "https://example.com/depot");
    }

    @Test
    void creationRedirige() throws Exception {
        mvc.perform(post("/enseignants").param("nom", "Neuf").param("prenom", "Ali")
                        .param("email", "web.ali@example.com").param("departement", "Informatique"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/enseignants"))
                .andExpect(flash().attribute("succes", "Enseignant ajouté"));
        assertThat(enseignants.findAll()).extracting(Enseignant::getEmail).contains("web.ali@example.com");
    }

    @Test
    void saisieInvalideReafficheLeFormulaire() throws Exception {
        mvc.perform(post("/etudiants").param("matricule", "WEB002").param("nom", "").param("prenom", "Sara")
                        .param("email", "pas-un-email"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "nom", "email"))
                .andExpect(content().string(containsString("Le nom est obligatoire")))
                .andExpect(content().string(containsString("value=\"WEB002\"")));
        // apostrophe typographique : Spring retire l'apostrophe droite des messages de formulaire
        mvc.perform(post("/etudiants").param("email", ""))
                .andExpect(content().string(containsString("L’email est obligatoire")));
        mvc.perform(post("/enseignants").param("email", ""))
                .andExpect(content().string(containsString("L’email est obligatoire")));
    }

    @Test
    void regleMetierDevientErreurGlobale() throws Exception {
        mvc.perform(post("/stages").param("sujet", "Autre sujet").param("dateDebut", LocalDate.now().toString())
                        .param("dateFin", LocalDate.now().plusDays(5).toString())
                        .param("etudiantId", etudiant.getId().toString())
                        .param("entrepriseId", entreprise.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("a déjà un stage")))
                .andExpect(content().string(containsString("value=\"Autre sujet\"")));
    }

    @Test
    void suppressionRefuseeDonneUnMessageFlash() throws Exception {
        mvc.perform(post("/enseignants/" + prof.getId() + "/supprimer"))
                .andExpect(redirectedUrl("/enseignants"))
                .andExpect(flash().attributeExists("erreur"));
        assertThat(enseignants.findById(prof.getId())).isNotNull();
    }

    @Test
    void mauvaisEnseignantRecoit403() throws Exception {
        mvc.perform(get("/encadrant/" + autre.getId() + "/stages/" + stage.getId()))
                .andExpect(status().isForbidden())
                .andExpect(content().string(containsString("Accès refusé")));
        mvc.perform(post("/encadrant/" + autre.getId() + "/stages/" + stage.getId() + "/etapes/" + etape.getId())
                        .param("valider", "true"))
                .andExpect(status().isForbidden());
    }

    @Test
    void objetInconnuRecoit404() throws Exception {
        mvc.perform(get("/etudiants/999999/modifier"))
                .andExpect(status().isNotFound())
                .andExpect(content().string(containsString("Page introuvable")));
    }

    @Test
    void validationEtapeParPost() throws Exception {
        String suiviUrl = "/encadrant/" + prof.getId() + "/stages/" + stage.getId();
        mvc.perform(post(suiviUrl + "/etapes/" + etape.getId()).param("valider", "true").param("commentaire", "Bien"))
                .andExpect(redirectedUrl(suiviUrl))
                .andExpect(flash().attribute("succes", "Étape validée"));
        assertThat(suivi.avancement(stage.getId())).isEqualTo(30);
    }

    @Test
    void formulaireDeSuiviInvalideDonneUnMessageFlash() throws Exception {
        String url = "/stagiaire/" + etudiant.getId() + "/stages/" + stage.getId();
        mvc.perform(post(url + "/etapes").param("titre", "Trop").param("pourcentage", "150"))
                .andExpect(redirectedUrl(url))
                .andExpect(flash().attribute("erreur", "Le pourcentage doit être entre 0 et 100"));
    }

    @Test
    void affectationEtRetraitEncadrant() throws Exception {
        String url = "/etudiants/" + etudiant.getId() + "/encadrant";
        mvc.perform(post(url).param("enseignantId", "")).andExpect(redirectedUrl("/etudiants"));
        assertThat(etudiants.findById(etudiant.getId()).getEncadrant()).isNull();
        mvc.perform(post(url).param("enseignantId", autre.getId().toString()));
        assertThat(etudiants.findById(etudiant.getId()).getEncadrant().getId()).isEqualTo(autre.getId());
    }

    private void liste(String url, String attendu, String absent) throws Exception {
        mvc.perform(get(url)).andExpect(status().isOk())
                .andExpect(content().string(containsString(attendu)))
                .andExpect(content().string(not(containsString(absent))));
    }

    @Test
    void rechercheEtudiantsIgnoreCasseEtAccents() throws Exception {
        etudiants.create(new Etudiant("WEB003", "Bélaïd", "Héla", "web.hela@example.com", "Réseaux"));
        liste("/etudiants?q=BELAID hela", "WEB003", "WEB001");
        liste("/etudiants?q=reseaux", "WEB003", "WEB001");
        liste("/etudiants?q=web001", "WEB001", "WEB003");
        page("/etudiants?q=", "WEB003");
        liste("/etudiants?q=introuvable", "Aucun étudiant ne correspond", "WEB001");
    }

    @Test
    void filtreEtudiantsSansEncadrant() throws Exception {
        etudiants.create(new Etudiant("WEB003", "Libre", "Ali", "web.libre@example.com", "ARSI"));
        liste("/etudiants?sansEncadrant=true", "WEB003", "WEB001");
        liste("/etudiants?q=ines&sansEncadrant=true", "Aucun étudiant ne correspond", "WEB001");
    }

    @Test
    void filtreStagesParTexteEtStatut() throws Exception {
        stages.create(new StageData("Projet futur", null, LocalDate.now().plusDays(60),
                LocalDate.now().plusDays(90), etudiant.getId(), entreprise.getId()));
        liste("/stages?statut=EN_COURS", "Sujet web de test", "Projet futur");
        liste("/stages?statut=A_VENIR", "Projet futur", "Sujet web de test");
        liste("/stages?q=futur&statut=", "Projet futur", "Sujet web de test");
        page("/stages?q=webcorp ines", "Sujet web de test");
        liste("/stages?q=futur&statut=EN_COURS", "Aucun stage ne correspond", "Projet futur");
    }

    @Test
    void texteRechercheEstEchappe() throws Exception {
        mvc.perform(get("/etudiants").param("q", "\"><script>alert(1)</script>"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("<script>alert(1)"))));
    }
}
