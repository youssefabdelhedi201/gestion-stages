package com.iit.stages.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.iit.stages.domain.entity.*;
import com.iit.stages.domain.repository.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

/** Tests de persistance : mapping JPA, relations, contraintes et requetes (Etudiant 3). */
@DataJpaTest
@ActiveProfiles("test")
class RepositoryTest {
    @Autowired TestEntityManager em;
    @Autowired EnseignantRepository enseignants;
    @Autowired EtudiantRepository etudiants;
    @Autowired EntrepriseRepository entreprises;
    @Autowired StageRepository stages;
    @Autowired ReunionRepository reunions;
    @Autowired ObservationRepository observations;
    @Autowired EtapeProgressionRepository etapes;
    @Autowired LivrableRepository livrables;

    private final LocalDate debut = LocalDate.of(2030, 3, 1);
    private final LocalDate fin = LocalDate.of(2030, 5, 31);

    private Enseignant enseignant;
    private Etudiant etudiant;
    private Entreprise entreprise;
    private Stage stage;

    @BeforeEach
    void donnees() {
        enseignant = enseignants.save(new Enseignant("Trabelsi", "Sami", "sami@test.tn", "Informatique"));
        etudiant = new Etudiant("M1", "Ali", "Ben", "ali@test.tn", "ARSI");
        etudiant.setEncadrant(enseignant);
        etudiants.save(etudiant);
        entreprise = entreprises.save(new Entreprise("SoftSfax", "Logiciel", "Sfax", "rh@soft.tn", "74000000"));
        stage = stages.save(nouveauStage(etudiant, debut, fin));
    }

    private Stage nouveauStage(Etudiant e, LocalDate d, LocalDate f) {
        Stage s = new Stage();
        s.setSujet("Sujet");
        s.setDateDebut(d);
        s.setDateFin(f);
        s.setEtudiant(e);
        s.setEntreprise(entreprise);
        return s;
    }

    @Test
    void relitUnStageAvecSesRelations() {
        em.flush();
        em.clear();

        Stage lu = stages.findById(stage.getId()).orElseThrow();
        assertThat(lu.getEtudiant().getNomComplet()).isEqualTo("Ben Ali");
        assertThat(lu.getEtudiant().getEncadrant().getEmail()).isEqualTo("sami@test.tn");
        assertThat(lu.getEntreprise().getNom()).isEqualTo("SoftSfax");
    }

    @Test
    void emailDEtudiantEstUnique() {
        assertThatThrownBy(() -> etudiants.saveAndFlush(new Etudiant("M2", "X", "Y", "ali@test.tn", null)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void matriculeEnDoubleRefuseParLaBase() {
        assertThatThrownBy(() -> etudiants.saveAndFlush(new Etudiant("M1", "X", "Y", "autre@test.tn", null)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void emailDEnseignantEstUnique() {
        assertThatThrownBy(() -> enseignants.saveAndFlush(new Enseignant("X", "Y", "sami@test.tn", null)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void nomDEntrepriseEstUnique() {
        assertThatThrownBy(() -> entreprises.saveAndFlush(new Entreprise("SoftSfax", null, null, null, null)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void trouveLesStagesDUnEncadrantDuPlusRecentAuPlusAncien() {
        Stage suivant = stages.save(nouveauStage(etudiant, debut.plusYears(1), fin.plusYears(1)));
        Etudiant sansEncadrant = etudiants.save(new Etudiant("M2", "Sans", "Prof", "sans@test.tn", "ARSI"));
        stages.save(nouveauStage(sansEncadrant, debut, fin));
        Enseignant autre = enseignants.save(new Enseignant("Gharbi", "Leila", "leila@test.tn", "Réseaux"));

        assertThat(stages.findByEncadrant(enseignant.getId())).containsExactly(suivant, stage);
        assertThat(stages.findByEncadrant(autre.getId())).isEmpty();
    }

    @Test
    void chevaucheDetecteUnePeriodeCommune() {
        Long id = etudiant.getId();
        // a l'interieur, autour, a cheval, et partageant un seul jour
        assertThat(stages.chevauche(id, debut.plusDays(5), fin.minusDays(5), 0L)).isTrue();
        assertThat(stages.chevauche(id, debut.minusDays(5), fin.plusDays(5), 0L)).isTrue();
        assertThat(stages.chevauche(id, debut.minusDays(5), debut.plusDays(5), 0L)).isTrue();
        assertThat(stages.chevauche(id, fin, fin.plusDays(30), 0L)).isTrue();
        assertThat(stages.chevauche(id, debut.minusDays(30), debut, 0L)).isTrue();
    }

    @Test
    void chevaucheRendFauxSansPeriodeCommune() {
        Long id = etudiant.getId();
        assertThat(stages.chevauche(id, fin.plusDays(1), fin.plusDays(30), 0L)).isFalse();
        assertThat(stages.chevauche(id, debut.minusDays(30), debut.minusDays(1), 0L)).isFalse();
        // un autre etudiant n'est pas concerne
        assertThat(stages.chevauche(id + 1000, debut, fin, 0L)).isFalse();
    }

    @Test
    void chevaucheIgnoreLeStageEnCoursDeModification() {
        assertThat(stages.chevauche(etudiant.getId(), debut, fin, stage.getId())).isFalse();
    }

    @Test
    void supprimerUnStageSupprimeToutSonSuivi() {
        reunions.save(new Reunion(stage, LocalDateTime.of(2030, 3, 10, 10, 0), "B12", "Point"));
        observations.save(new Observation(stage, "Bien", "Continuer"));
        etapes.save(new EtapeProgression(stage, "Analyse", "Fait", 20));
        livrables.save(new Livrable(stage, "Code", "https://example.com", null));
        em.flush();
        em.clear();

        stages.delete(stages.findById(stage.getId()).orElseThrow());
        em.flush();

        assertThat(reunions.count()).isZero();
        assertThat(observations.count()).isZero();
        assertThat(etapes.count()).isZero();
        assertThat(livrables.count()).isZero();
        // l'etudiant et l'entreprise ne font pas partie du stage : ils restent
        assertThat(etudiants.count()).isEqualTo(1);
        assertThat(entreprises.count()).isEqualTo(1);
    }

    @Test
    void leStatutDUneEtapeEstStockeEnTexte() {
        EtapeProgression etape = etapes.save(new EtapeProgression(stage, "Analyse", "Fait", 20));
        em.flush();

        Object valeur = em.getEntityManager()
                .createNativeQuery("select statut from etape_progression where id = " + etape.getId())
                .getSingleResult();
        assertThat(valeur).isEqualTo("DECLAREE");
    }
}
