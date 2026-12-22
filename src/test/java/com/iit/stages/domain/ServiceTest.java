package com.iit.stages.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.iit.stages.domain.entity.*;
import com.iit.stages.domain.exception.*;
import com.iit.stages.domain.service.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/** Tests des regles metier des services (Etudiant 3). */
@DataJpaTest
@ActiveProfiles("test")
@Import({EnseignantService.class, EtudiantService.class, EntrepriseService.class, StageService.class,
        SuiviService.class, StatistiqueService.class})
class ServiceTest {
    @Autowired TestEntityManager em;
    @Autowired EnseignantService enseignants;
    @Autowired EtudiantService etudiants;
    @Autowired EntrepriseService entreprises;
    @Autowired StageService stages;
    @Autowired SuiviService suivi;
    @Autowired StatistiqueService statistiques;

    private final LocalDate aujourdhui = LocalDate.now();
    private final LocalDateTime demain = LocalDateTime.now().plusDays(1);

    private Enseignant sami;
    private Enseignant leila;
    private Etudiant ali;
    private Etudiant mona;
    private Entreprise soft;
    private Stage stage; // stage d'Ali, en cours, encadre par Sami

    @BeforeEach
    void donnees() {
        sami = enseignants.create(new Enseignant("Trabelsi", "Sami", "sami@test.tn", "Informatique"));
        leila = enseignants.create(new Enseignant("Gharbi", "Leila", "leila@test.tn", "Réseaux"));
        ali = etudiants.create(new Etudiant("M1", "Ali", "Ben", "ali@test.tn", "ARSI"));
        mona = etudiants.create(new Etudiant("M2", "Mona", "Sassi", "mona@test.tn", "ARSI"));
        etudiants.affecterEncadrant(ali.getId(), sami.getId());
        soft = entreprises.create(new Entreprise("SoftSfax", "Logiciel", "Sfax", null, null));
        stage = stages.create(donneesStage(ali, -30, 60));
    }

    /** Dates en jours par rapport a aujourd'hui. */
    private StageData donneesStage(Etudiant etudiant, int debut, int fin) {
        return new StageData("Sujet", null, aujourdhui.plusDays(debut), aujourdhui.plusDays(fin),
                etudiant.getId(), soft.getId());
    }

    private EtapeProgression declarer(int pourcentage) {
        return suivi.declarerAvancement(ali.getId(), stage.getId(), "Etape", "Travail", pourcentage);
    }

    private void refuse(ThrowingCallable action) {
        assertThatThrownBy(action).isInstanceOf(BusinessRuleException.class);
    }

    private void interdit(ThrowingCallable action) {
        assertThatThrownBy(action).isInstanceOf(AccesRefuseException.class);
    }

    private void introuvable(ThrowingCallable action) {
        assertThatThrownBy(action).isInstanceOf(NotFoundException.class);
    }

    // ---- enseignants ----
    @Test
    void emailDEnseignantDejaUtiliseRefuse() {
        refuse(() -> enseignants.create(new Enseignant("X", "Y", "sami@test.tn", null)));
        refuse(() -> enseignants.update(leila.getId(), new Enseignant("Gharbi", "Leila", "sami@test.tn", null)));
    }

    @Test
    void unEnseignantPeutGarderSonEmailEnModifiantSaFiche() {
        enseignants.update(sami.getId(), new Enseignant("Trabelsi", "Sami", "sami@test.tn", "Data"));
        assertThat(enseignants.findById(sami.getId()).getDepartement()).isEqualTo("Data");
    }

    @Test
    void unEnseignantQuiEncadreNePeutPasEtreSupprime() {
        refuse(() -> enseignants.delete(sami.getId()));
        enseignants.delete(leila.getId());
        assertThat(enseignants.findAll()).containsExactly(sami);
    }

    // ---- entreprises ----
    @Test
    void nomDEntrepriseEnDoubleRefuseSansTenirCompteDeLaCasse() {
        refuse(() -> entreprises.create(new Entreprise("SOFTSFAX", null, null, null, null)));
        Entreprise net = entreprises.create(new Entreprise("NetPlus", null, null, null, null));
        refuse(() -> entreprises.update(net.getId(), new Entreprise("softsfax", null, null, null, null)));
        entreprises.update(net.getId(), new Entreprise("NETPLUS", null, "Tunis", null, null));
        assertThat(entreprises.findById(net.getId()).getVille()).isEqualTo("Tunis");
    }

    @Test
    void uneEntrepriseAvecDesStagesNePeutPasEtreSupprimee() {
        refuse(() -> entreprises.delete(soft.getId()));
        Entreprise net = entreprises.create(new Entreprise("NetPlus", null, null, null, null));
        entreprises.delete(net.getId());
        assertThat(entreprises.findAll()).containsExactly(soft);
    }

    // ---- etudiants ----
    @Test
    void emailOuMatriculeDejaUtiliseRefuse() {
        refuse(() -> etudiants.create(new Etudiant("M9", "X", "Y", "ali@test.tn", null)));
        refuse(() -> etudiants.create(new Etudiant("M1", "X", "Y", "neuf@test.tn", null)));
        refuse(() -> etudiants.update(mona.getId(), new Etudiant("M2", "Mona", "Sassi", "ali@test.tn", null)));
        refuse(() -> etudiants.update(mona.getId(), new Etudiant("M1", "Mona", "Sassi", "mona@test.tn", null)));
    }

    @Test
    void modifierUnEtudiantNeChangePasSonEncadrant() {
        etudiants.update(ali.getId(), new Etudiant("M1", "Ali", "Ben", "ali@test.tn", "GL"));

        Etudiant lu = etudiants.findById(ali.getId());
        assertThat(lu.getFiliere()).isEqualTo("GL");
        assertThat(lu.getEncadrant()).isEqualTo(sami);
    }

    @Test
    void laCreationNAffecteAucunEncadrant() {
        Etudiant e = new Etudiant("M3", "Nour", "Kefi", "nour@test.tn", null);
        e.setEncadrant(sami);
        assertThat(etudiants.create(e).getEncadrant()).isNull();
    }

    @Test
    void affecteRetireEtRefuseUnEnseignantInconnu() {
        etudiants.affecterEncadrant(mona.getId(), leila.getId());
        assertThat(etudiants.findByEncadrant(leila.getId())).containsExactly(mona);
        etudiants.affecterEncadrant(mona.getId(), null);
        assertThat(etudiants.findByEncadrant(leila.getId())).isEmpty();
        introuvable(() -> etudiants.affecterEncadrant(mona.getId(), 9999L));
    }

    @Test
    void unEtudiantAvecUnStageNePeutPasEtreSupprime() {
        refuse(() -> etudiants.delete(ali.getId()));
        etudiants.delete(mona.getId());
        assertThat(etudiants.findAll()).containsExactly(ali);
    }

    // ---- stages ----
    @Test
    void laDateDeFinNePeutPasPrecederLeDebut() {
        refuse(() -> stages.create(donneesStage(mona, 10, 9)));
        refuse(() -> stages.update(stage.getId(), donneesStage(ali, 10, 9)));
        assertThat(stages.create(donneesStage(mona, 10, 10)).getId()).isNotNull();
    }

    @Test
    void deuxStagesDUnEtudiantNeSeChevauchentPas() {
        refuse(() -> stages.create(donneesStage(ali, 60, 90))); // commence le dernier jour
        Stage suivant = stages.create(donneesStage(ali, 61, 90));
        refuse(() -> stages.update(suivant.getId(), donneesStage(ali, 50, 90)));
        assertThat(stages.create(donneesStage(mona, -30, 60)).getId()).isNotNull();
    }

    @Test
    void unStagePeutEtreModifieSansSeChevaucherLuiMeme() {
        stages.update(stage.getId(), donneesStage(ali, -20, 70));
        assertThat(stages.findById(stage.getId()).getDateFin()).isEqualTo(aujourdhui.plusDays(70));
    }

    @Test
    void etudiantOuEntrepriseInconnusRefuses() {
        introuvable(() -> stages.create(new StageData("S", null, aujourdhui, aujourdhui, 9999L, soft.getId())));
        introuvable(() -> stages.create(new StageData("S", null, aujourdhui, aujourdhui, mona.getId(), 9999L)));
        introuvable(() -> stages.findById(9999L));
    }

    @Test
    void leStatutSeDeduitDesDates() {
        assertThat(stage.getStatut()).isEqualTo(StatutStage.EN_COURS);
        assertThat(stages.create(donneesStage(mona, 1, 10)).getStatut()).isEqualTo(StatutStage.A_VENIR);
        assertThat(stages.create(donneesStage(mona, -10, -1)).getStatut()).isEqualTo(StatutStage.TERMINE);
    }

    @Test
    void supprimerUnStageSupprimeSonSuivi() {
        suivi.planifierReunion(sami.getId(), stage.getId(), demain, "B12", "Point");
        suivi.ajouterObservation(sami.getId(), stage.getId(), "Bien", null);
        declarer(10);
        suivi.deposerLivrable(ali.getId(), stage.getId(), "Code", "https://example.com", null);
        em.flush();
        em.clear(); // comme dans une nouvelle requete HTTP

        stages.delete(stage.getId());

        assertThat(suivi.reunions(stage.getId())).isEmpty();
        assertThat(suivi.observations(stage.getId())).isEmpty();
        assertThat(suivi.etapes(stage.getId())).isEmpty();
        assertThat(suivi.livrables(stage.getId())).isEmpty();
    }

    // ---- encadrant ----
    @Test
    void lEncadrantGereLesReunionsEtLesObservations() {
        Reunion r = suivi.planifierReunion(sami.getId(), stage.getId(), demain, "B12", "Point");
        suivi.modifierReunion(sami.getId(), r.getId(), demain, "B14", "Bilan", "Fait");
        assertThat(suivi.reunions(stage.getId())).singleElement()
                .satisfies(x -> assertThat(x.getCompteRendu()).isEqualTo("Fait"));

        suivi.ajouterObservation(sami.getId(), stage.getId(), "Bien", "Continuer");
        assertThat(suivi.observations(stage.getId())).hasSize(1);

        suivi.supprimerReunion(sami.getId(), r.getId());
        assertThat(suivi.reunions(stage.getId())).isEmpty();
    }

    @Test
    void unAutreEnseignantEstRefusePartout() {
        Reunion r = suivi.planifierReunion(sami.getId(), stage.getId(), demain, "B12", "Point");
        EtapeProgression etape = declarer(10);
        Long autre = leila.getId();

        interdit(() -> suivi.stageEncadre(autre, stage.getId()));
        interdit(() -> suivi.planifierReunion(autre, stage.getId(), demain, "X", "Y"));
        interdit(() -> suivi.modifierReunion(autre, r.getId(), demain, "X", "Y", null));
        interdit(() -> suivi.supprimerReunion(autre, r.getId()));
        interdit(() -> suivi.ajouterObservation(autre, stage.getId(), "X", null));
        interdit(() -> suivi.evaluerEtape(autre, etape.getId(), true, null));
        assertThat(etape.getStatut()).isEqualTo(StatutEtape.DECLAREE);
        assertThat(suivi.reunions(stage.getId())).hasSize(1);
    }

    @Test
    void sansEncadrantPersonneNePeutSuivreLeStage() {
        etudiants.affecterEncadrant(ali.getId(), null);
        interdit(() -> suivi.stageEncadre(sami.getId(), stage.getId()));
    }

    @Test
    void reunionOuEtapeInconnueRefusee() {
        introuvable(() -> suivi.supprimerReunion(sami.getId(), 9999L));
        introuvable(() -> suivi.evaluerEtape(sami.getId(), 9999L, true, null));
    }

    @Test
    void uneEtapeNEstEvalueeQuUneFois() {
        EtapeProgression validee = declarer(10);
        EtapeProgression refusee = declarer(20);
        suivi.evaluerEtape(sami.getId(), validee.getId(), true, "Ok");
        suivi.evaluerEtape(sami.getId(), refusee.getId(), false, "A refaire");

        assertThat(validee.getStatut()).isEqualTo(StatutEtape.VALIDEE);
        assertThat(refusee.getStatut()).isEqualTo(StatutEtape.REFUSEE);
        refuse(() -> suivi.evaluerEtape(sami.getId(), validee.getId(), false, null));
        refuse(() -> suivi.evaluerEtape(sami.getId(), refusee.getId(), true, null));
    }

    @Test
    void lAvancementNeCompteQueLesEtapesValidees() {
        assertThat(suivi.avancement(stage.getId())).isZero();
        suivi.evaluerEtape(sami.getId(), declarer(50).getId(), true, null);
        suivi.evaluerEtape(sami.getId(), declarer(30).getId(), true, null); // le maximum reste 50
        suivi.evaluerEtape(sami.getId(), declarer(90).getId(), false, null);
        declarer(80); // pas encore evaluee

        assertThat(suivi.avancement(stage.getId())).isEqualTo(50);
    }

    // ---- stagiaire ----
    @Test
    void unAutreEtudiantEstRefuse() {
        interdit(() -> suivi.stageDe(mona.getId(), stage.getId()));
        interdit(() -> suivi.declarerAvancement(mona.getId(), stage.getId(), "X", null, 10));
        interdit(() -> suivi.deposerLivrable(mona.getId(), stage.getId(), "X", "https://example.com", null));
        assertThat(suivi.etapes(stage.getId())).isEmpty();
        assertThat(suivi.livrables(stage.getId())).isEmpty();
    }

    @Test
    void lePourcentageResteEntre0Et100() {
        refuse(() -> declarer(-1));
        refuse(() -> declarer(101));
        declarer(0);
        declarer(100);
        assertThat(suivi.etapes(stage.getId())).hasSize(2);
    }

    @Test
    void pasDAvancementAvantLeDebutDuStage() {
        Stage futur = stages.create(donneesStage(mona, 1, 10));
        refuse(() -> suivi.declarerAvancement(mona.getId(), futur.getId(), "X", null, 10));
    }

    @ParameterizedTest
    @ValueSource(strings = {"javascript:alert(1)", "JavaScript:alert(1)", "data:text/html,x", "ftp://example.com",
            "example.com", "http://", "https://exemple.com/a b"})
    void unLienInvalideEstRefuse(String lien) {
        refuse(() -> suivi.deposerLivrable(ali.getId(), stage.getId(), "X", lien, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"http://example.com", "HTTPS://github.com/x/y?tab=1"})
    void unLienHttpOuHttpsEstAccepte(String lien) {
        suivi.deposerLivrable(ali.getId(), stage.getId(), "Code", lien, null);
        assertThat(suivi.livrables(stage.getId())).hasSize(1);
    }

    // ---- statistiques ----
    @Test
    void calculeLesStatistiques() {
        stages.create(donneesStage(mona, 1, 10));
        declarer(10);
        suivi.evaluerEtape(sami.getId(), declarer(20).getId(), true, null);

        Statistiques s = statistiques.calculer();

        assertThat(s.totalStages()).isEqualTo(2);
        assertThat(s.parStatut()).isEqualTo(Map.of("EN_COURS", 1L, "A_VENIR", 1L));
        assertThat(s.parEntreprise()).isEqualTo(Map.of("SoftSfax", 2L));
        assertThat(s.parEncadrant()).isEqualTo(Map.of("Sami Trabelsi", 1L, "Non affecté", 1L));
        assertThat(s.etudiantsSansEncadrant()).isEqualTo(1);
        assertThat(s.etapesEnAttente()).isEqualTo(1);
    }
}
