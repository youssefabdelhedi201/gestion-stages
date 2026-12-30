package com.iit.stages.security;

import static com.iit.stages.security.ConnexionDeTest.compte;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.iit.stages.domain.entity.*;
import com.iit.stages.domain.exception.BusinessRuleException;
import com.iit.stages.domain.service.*;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.FormLoginRequestBuilder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/** Connexion, inscription et droits de chaque role. Aucune requete n est connectee par defaut ici. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SecuriteTest {
    private static final String MDP = "motdepasse1";

    @Autowired MockMvc mvc;
    @Autowired CompteService comptes;
    @Autowired EnseignantService enseignants;
    @Autowired EtudiantService etudiants;
    @Autowired EntrepriseService entreprises;
    @Autowired StageService stages;

    Enseignant prof;
    Enseignant autreProf;
    Etudiant eleve;
    Etudiant autreEleve;
    Stage stage;

    @BeforeEach
    void donnees() {
        prof = enseignants.create(new Enseignant("Secprof", "Nadia", "sec.prof@test.tn", "Info"));
        autreProf = enseignants.create(new Enseignant("Secautre", "Karim", "sec.autre@test.tn", "Info"));
        eleve = etudiants.create(new Etudiant("SEC1", "Seceleve", "Ines", "sec.eleve@test.tn", "ARSI"));
        autreEleve = etudiants.create(new Etudiant("SEC2", "Secautre", "Ali", "sec.autre.eleve@test.tn", "ARSI"));
        etudiants.affecterEncadrant(eleve.getId(), prof.getId());
        Entreprise ent = entreprises.create(new Entreprise("SecCorp", "IT", "Sfax", "rh@sec.tn", "74000000"));
        stage = stages.create(new StageData("Sujet", null, LocalDate.now(), LocalDate.now().plusDays(30),
                eleve.getId(), ent.getId()));
        comptes.creerAdministrateur("sec.admin@test.tn", MDP);
    }

    private FormLoginRequestBuilder connexion(String email, String motDePasse) {
        return formLogin("/connexion").user("email", email).password("motDePasse", motDePasse);
    }

    private void interdit(UtilisateurConnecte qui, MockHttpServletRequestBuilder... requetes) throws Exception {
        for (var r : requetes) mvc.perform(r.with(user(qui)).with(csrf())).andExpect(status().isForbidden());
    }

    private void permis(UtilisateurConnecte qui, String... urls) throws Exception {
        for (String url : urls) mvc.perform(get(url).with(user(qui))).andExpect(status().isOk());
    }

    // ---------- sans connexion ----------
    @Test
    void sansConnexionLesPagesRenvoientVersLaConnexion() throws Exception {
        for (String url : new String[] {"/", "/etudiants", "/stages/nouveau", "/encadrant", "/encadrant/" + prof.getId(),
                "/stagiaire/" + eleve.getId(), "/csr/index.html", "/h2-console/"}) {
            mvc.perform(get(url)).andExpect(redirectedUrl("/connexion"));
        }
        mvc.perform(get("/connexion")).andExpect(status().isOk()).andExpect(content().string(containsString("name=\"motDePasse\"")));
        mvc.perform(get("/inscription")).andExpect(status().isOk());
        mvc.perform(get("/css/app.css")).andExpect(status().isOk());
    }

    @Test
    void sansConnexionLApiRepond401() throws Exception {
        for (String url : new String[] {"/api/etudiants", "/api/stages", "/api/moi", "/api/etudiants/" + eleve.getId() + "/stages"}) {
            mvc.perform(get(url)).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.detail").value("Connexion requise"));
        }
        mvc.perform(delete("/api/etudiants/" + autreEleve.getId()).with(csrf())).andExpect(status().isUnauthorized());
        assertThat(etudiants.findById(autreEleve.getId())).isNotNull();
    }

    // ---------- connexion ----------
    @Test
    void connexionAdministrateur() throws Exception {
        mvc.perform(connexion("sec.admin@test.tn", MDP)).andExpect(redirectedUrl("/")).andExpect(authenticated().withRoles("ADMIN"));
        mvc.perform(connexion("sec.admin@test.tn", "faux")).andExpect(redirectedUrl("/connexion?erreur")).andExpect(unauthenticated());
        mvc.perform(connexion("inconnu@test.tn", MDP)).andExpect(redirectedUrl("/connexion?erreur")).andExpect(unauthenticated());
    }

    @Test
    void accueilDependDuRole() throws Exception {
        mvc.perform(get("/").with(user(compte(Role.ADMIN, null)))).andExpect(content().string(containsString("Tableau de bord")));
        mvc.perform(get("/").with(user(compte(Role.ENSEIGNANT, prof.getId())))).andExpect(redirectedUrl("/encadrant"));
        mvc.perform(get("/encadrant").with(user(compte(Role.ENSEIGNANT, prof.getId())))).andExpect(redirectedUrl("/encadrant/" + prof.getId()));
        mvc.perform(get("/").with(user(compte(Role.ETUDIANT, eleve.getId())))).andExpect(redirectedUrl("/stagiaire"));
        mvc.perform(get("/stagiaire").with(user(compte(Role.ETUDIANT, eleve.getId())))).andExpect(redirectedUrl("/stagiaire/" + eleve.getId()));
    }

    @Test
    void deconnexion() throws Exception {
        mvc.perform(post("/deconnexion").with(user(compte(Role.ADMIN, null))).with(csrf()))
                .andExpect(redirectedUrl("/connexion?deconnecte")).andExpect(unauthenticated());
    }

    // ---------- inscription ----------
    private MockHttpServletRequestBuilder inscription(String email, String mdp, String confirmation) {
        return post("/inscription").with(csrf()).param("email", email).param("motDePasse", mdp).param("confirmation", confirmation);
    }

    @Test
    void inscriptionPuisConnexion() throws Exception {
        mvc.perform(inscription("sec.eleve@test.tn", MDP, MDP)).andExpect(redirectedUrl("/connexion"));
        Utilisateur u = comptes.findByEmail("sec.eleve@test.tn").orElseThrow();
        assertThat(u.getRole()).isEqualTo(Role.ETUDIANT);
        assertThat(u.getPersonneId()).isEqualTo(eleve.getId());
        assertThat(u.getMotDePasse()).startsWith("$2").doesNotContain(MDP);
        mvc.perform(connexion("sec.eleve@test.tn", MDP)).andExpect(authenticated().withRoles("ETUDIANT"));

        mvc.perform(inscription("sec.prof@test.tn", MDP, MDP).param("role", "ADMIN")).andExpect(redirectedUrl("/connexion"));
        assertThat(comptes.findByEmail("sec.prof@test.tn").orElseThrow().getRole()).isEqualTo(Role.ENSEIGNANT);
    }

    @Test
    void inscriptionsRefusees() throws Exception {
        mvc.perform(inscription("inconnu@test.tn", MDP, MDP)).andExpect(status().isOk()).andExpect(content().string(containsString("Email inconnu")));
        mvc.perform(inscription("sec.admin@test.tn", MDP, MDP)).andExpect(content().string(containsString("Un compte existe déjà")));
        mvc.perform(inscription("sec.eleve@test.tn", "court", "court")).andExpect(content().string(containsString("entre 8 et 72")));
        mvc.perform(inscription("sec.eleve@test.tn", MDP, "autre")).andExpect(content().string(containsString("sont différents")))
                .andExpect(content().string(not(containsString(MDP))));
        mvc.perform(inscription("sec.eleve@test.tn", "é".repeat(40), "é".repeat(40))).andExpect(content().string(containsString("trop long")));
        assertThat(comptes.findByEmail("sec.eleve@test.tn")).isEmpty();
        comptes.inscrire("sec.eleve@test.tn", MDP);
        assertThatThrownBy(() -> comptes.inscrire("sec.eleve@test.tn", "autremotdepasse")).isInstanceOf(BusinessRuleException.class);
    }

    // ---------- droits ----------
    @Test
    void etudiantLimiteASonEspace() throws Exception {
        var moi = compte(Role.ETUDIANT, eleve.getId());
        permis(moi, "/stagiaire/" + eleve.getId(), "/stagiaire/" + eleve.getId() + "/stages/" + stage.getId(),
                "/api/etudiants/" + eleve.getId() + "/stages", "/csr/index.html");
        interdit(moi, get("/etudiants"), get("/stages"), get("/h2-console/"), get("/encadrant"), get("/encadrant/" + prof.getId()),
                get("/encadrant/" + eleve.getId()), get("/stagiaire/" + autreEleve.getId()), post("/etudiants/" + eleve.getId() + "/supprimer"),
                get("/api/etudiants"), get("/api/statistiques"), get("/api/etudiants/" + autreEleve.getId() + "/stages"),
                put("/api/etudiants/" + eleve.getId() + "/encadrant"), delete("/api/stages/" + stage.getId()),
                get("/api/enseignants/" + prof.getId() + "/stages"), put("/api/enseignants/" + prof.getId() + "/etapes/1"));
    }

    @Test
    void enseignantLimiteASonEspace() throws Exception {
        var moi = compte(Role.ENSEIGNANT, prof.getId());
        permis(moi, "/encadrant/" + prof.getId(), "/encadrant/" + prof.getId() + "/stages/" + stage.getId(),
                "/api/enseignants/" + prof.getId() + "/etudiants", "/api/enseignants/" + prof.getId() + "/stages/" + stage.getId());
        interdit(moi, get("/enseignants"), get("/entreprises"), get("/encadrant/" + autreProf.getId()), get("/stagiaire/" + eleve.getId()),
                get("/stagiaire/" + prof.getId()), get("/api/enseignants"), get("/api/enseignants/" + prof.getId()),
                get("/api/enseignants/" + autreProf.getId() + "/etudiants"), delete("/api/enseignants/" + prof.getId()),
                delete("/api/enseignants/" + autreProf.getId() + "/reunions/1"), post("/enseignants/" + autreProf.getId() + "/supprimer"));
    }

    @Test
    void administrateurGereMaisNEntrePasDansLesEspaces() throws Exception {
        var admin = compte(Role.ADMIN, null);
        permis(admin, "/", "/etudiants", "/enseignants", "/entreprises", "/stages", "/api/etudiants", "/api/statistiques");
        interdit(admin, get("/encadrant"), get("/encadrant/" + prof.getId()), get("/stagiaire/" + eleve.getId()),
                get("/api/enseignants/" + prof.getId() + "/stages"), get("/api/etudiants/" + eleve.getId() + "/stages"));
    }

    @Test
    void pageRefuseeEstLisible() throws Exception {
        mvc.perform(get("/etudiants").with(user(compte(Role.ETUDIANT, eleve.getId())))).andExpect(status().isForbidden())
                .andExpect(forwardedUrl("/acces-refuse"));
        mvc.perform(get("/api/etudiants").with(user(compte(Role.ETUDIANT, eleve.getId()))))
                .andExpect(jsonPath("$.status").value(403)).andExpect(jsonPath("$.detail").value("Accès refusé"));
    }

    @Test
    void modificationSansJetonCsrfRefusee() throws Exception {
        var admin = compte(Role.ADMIN, null);
        mvc.perform(delete("/api/etudiants/" + autreEleve.getId()).with(user(admin))).andExpect(status().isForbidden());
        mvc.perform(post("/etudiants/" + autreEleve.getId() + "/supprimer").with(user(admin))).andExpect(redirectedUrl("/connexion"));
        assertThat(etudiants.findById(autreEleve.getId())).isNotNull();
        mvc.perform(delete("/api/etudiants/" + autreEleve.getId()).with(user(admin)).with(csrf())).andExpect(status().isNoContent());
    }

    @Test
    void menuSelonLeRoleEtFormulairesProteges() throws Exception {
        mvc.perform(get("/etudiants").with(user(compte(Role.ADMIN, null))))
                .andExpect(content().string(containsString("name=\"_csrf\""))).andExpect(content().string(containsString("href=\"/entreprises\"")));
        mvc.perform(get("/stagiaire/" + eleve.getId()).with(user(compte(Role.ETUDIANT, eleve.getId()))))
                .andExpect(content().string(not(containsString("href=\"/entreprises\"")))).andExpect(content().string(containsString("Déconnexion")));
    }

    @Test
    void moiDonneLeRoleSansLeMotDePasse() throws Exception {
        mvc.perform(get("/api/moi").with(user(compte(Role.ENSEIGNANT, prof.getId())))).andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ENSEIGNANT")).andExpect(jsonPath("$.personneId").value(prof.getId()))
                .andExpect(jsonPath("$.csrf").isNotEmpty()).andExpect(jsonPath("$.motDePasse").doesNotExist());
    }

    // ---------- le compte suit la personne ----------
    @Test
    void compteSuitLEmailEtDisparaitAvecLaPersonne() {
        comptes.inscrire("sec.autre.eleve@test.tn", MDP);
        etudiants.update(autreEleve.getId(), new Etudiant("SEC2", "Secautre", "Ali", "nouveau@test.tn", "ARSI"));
        assertThat(comptes.findByEmail("nouveau@test.tn")).isPresent();
        assertThat(comptes.findByEmail("sec.autre.eleve@test.tn")).isEmpty();
        assertThatThrownBy(() -> etudiants.update(autreEleve.getId(), new Etudiant("SEC2", "Secautre", "Ali", "sec.admin@test.tn", "ARSI")))
                .isInstanceOf(BusinessRuleException.class);
        etudiants.delete(autreEleve.getId());
        assertThat(comptes.findByEmail("nouveau@test.tn")).isEmpty();

        comptes.inscrire("sec.autre@test.tn", MDP);
        enseignants.delete(autreProf.getId());
        assertThat(comptes.findByEmail("sec.autre@test.tn")).isEmpty();
    }

    @Test
    void unSeulAdministrateurAuDemarrage() {
        comptes.creerAdministrateur("second@test.tn", MDP);
        assertThat(comptes.findByEmail("second@test.tn")).isEmpty();
    }
}
