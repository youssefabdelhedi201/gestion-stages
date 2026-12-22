package com.iit.stages.domain.service;

import com.iit.stages.domain.entity.*;
import com.iit.stages.domain.exception.*;
import com.iit.stages.domain.repository.*;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Suivi d'un stage. Regle d'acces : l'enseignant doit etre l'encadrant de l'etudiant du stage,
 * et l'etudiant ne peut agir que sur son propre stage.
 */
@Service
@Transactional(readOnly = true)
public class SuiviService {
    private final StageService stages;
    private final ReunionRepository reunions;
    private final ObservationRepository observations;
    private final EtapeProgressionRepository etapes;
    private final LivrableRepository livrables;

    public SuiviService(StageService stages, ReunionRepository reunions, ObservationRepository observations,
                        EtapeProgressionRepository etapes, LivrableRepository livrables) {
        this.stages = stages; this.reunions = reunions; this.observations = observations;
        this.etapes = etapes; this.livrables = livrables;
    }

    // ---- consultation ----
    public List<Reunion> reunions(Long stageId) { return reunions.findByStageIdOrderByDateHeureDesc(stageId); }
    public List<Observation> observations(Long stageId) { return observations.findByStageIdOrderByIdDesc(stageId); }
    public List<EtapeProgression> etapes(Long stageId) { return etapes.findByStageIdOrderByIdDesc(stageId); }
    public List<Livrable> livrables(Long stageId) { return livrables.findByStageIdOrderByIdDesc(stageId); }

    /** Avancement = plus grand pourcentage parmi les etapes validees. */
    public int avancement(Long stageId) {
        return etapes(stageId).stream()
                .filter(e -> e.getStatut() == StatutEtape.VALIDEE)
                .mapToInt(EtapeProgression::getPourcentage).max().orElse(0);
    }

    // ---- enseignant encadrant ----
    public Stage stageEncadre(Long enseignantId, Long stageId) {
        Stage stage = stages.findById(stageId);
        Enseignant encadrant = stage.getEtudiant().getEncadrant();
        if (encadrant == null || !encadrant.getId().equals(enseignantId)) {
            throw new AccesRefuseException("Vous n'êtes pas l'encadrant de ce stage");
        }
        return stage;
    }

    @Transactional
    public Reunion planifierReunion(Long enseignantId, Long stageId, LocalDateTime dateHeure, String lieu, String ordreDuJour) {
        return reunions.save(new Reunion(stageEncadre(enseignantId, stageId), dateHeure, lieu, ordreDuJour));
    }

    @Transactional
    public Reunion modifierReunion(Long enseignantId, Long reunionId, LocalDateTime dateHeure, String lieu,
                                   String ordreDuJour, String compteRendu) {
        Reunion r = reunion(enseignantId, reunionId);
        r.setDateHeure(dateHeure);
        r.setLieu(lieu);
        r.setOrdreDuJour(ordreDuJour);
        r.setCompteRendu(compteRendu);
        return r;
    }

    @Transactional
    public void supprimerReunion(Long enseignantId, Long reunionId) { reunions.delete(reunion(enseignantId, reunionId)); }

    private Reunion reunion(Long enseignantId, Long reunionId) {
        Reunion r = reunions.findById(reunionId).orElseThrow(() -> new NotFoundException("Réunion introuvable"));
        stageEncadre(enseignantId, r.getStage().getId());
        return r;
    }

    @Transactional
    public Observation ajouterObservation(Long enseignantId, Long stageId, String contenu, String recommandation) {
        return observations.save(new Observation(stageEncadre(enseignantId, stageId), contenu, recommandation));
    }

    @Transactional
    public EtapeProgression evaluerEtape(Long enseignantId, Long etapeId, boolean valider, String commentaire) {
        EtapeProgression etape = etapes.findById(etapeId).orElseThrow(() -> new NotFoundException("Étape introuvable"));
        stageEncadre(enseignantId, etape.getStage().getId());
        if (etape.getStatut() != StatutEtape.DECLAREE) throw new BusinessRuleException("Cette étape est déjà évaluée");
        etape.evaluer(valider ? StatutEtape.VALIDEE : StatutEtape.REFUSEE, commentaire);
        return etape;
    }

    // ---- etudiant stagiaire ----
    public Stage stageDe(Long etudiantId, Long stageId) {
        Stage stage = stages.findById(stageId);
        if (!stage.getEtudiant().getId().equals(etudiantId)) {
            throw new AccesRefuseException("Ce stage n'est pas le vôtre");
        }
        return stage;
    }

    @Transactional
    public EtapeProgression declarerAvancement(Long etudiantId, Long stageId, String titre, String travaux, int pourcentage) {
        if (pourcentage < 0 || pourcentage > 100) throw new BusinessRuleException("Le pourcentage doit être entre 0 et 100");
        Stage stage = stageDe(etudiantId, stageId);
        if (stage.getStatut() == StatutStage.A_VENIR) throw new BusinessRuleException("Le stage n'a pas encore commencé");
        return etapes.save(new EtapeProgression(stage, titre, travaux, pourcentage));
    }

    @Transactional
    public Livrable deposerLivrable(Long etudiantId, Long stageId, String titre, String lien, String description) {
        // seuls http/https : evite un lien "javascript:" affiche ensuite dans la page
        if (!lien.matches("(?i)^https?://\\S+$")) throw new BusinessRuleException("Le lien doit commencer par http:// ou https://");
        return livrables.save(new Livrable(stageDe(etudiantId, stageId), titre, lien, description));
    }
}
