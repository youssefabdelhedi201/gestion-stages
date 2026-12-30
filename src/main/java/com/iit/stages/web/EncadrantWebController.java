package com.iit.stages.web;

import com.iit.stages.domain.entity.Stage;
import com.iit.stages.domain.service.*;
import com.iit.stages.security.UtilisateurConnecte;
import com.iit.stages.web.form.*;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Espace de l'enseignant encadrant. SuiviService refuse (403) l'accès au stage d'un autre. */
@Controller
@RequestMapping("/encadrant")
public class EncadrantWebController {
    private static final String SUIVI = "redirect:/encadrant/{enseignantId}/stages/{stageId}";

    private final EnseignantService enseignants;
    private final EtudiantService etudiants;
    private final StageService stages;
    private final SuiviService suivi;

    public EncadrantWebController(EnseignantService enseignants, EtudiantService etudiants,
                                  StageService stages, SuiviService suivi) {
        this.enseignants = enseignants; this.etudiants = etudiants; this.stages = stages; this.suivi = suivi;
    }

    /** L'enseignant connecté arrive dans son propre espace. */
    @GetMapping
    public String monEspace(@AuthenticationPrincipal UtilisateurConnecte moi) {
        return "redirect:/encadrant/" + moi.getPersonneId();
    }

    @GetMapping("/{enseignantId}")
    public String tableau(@PathVariable Long enseignantId, Model model) {
        model.addAttribute("enseignant", enseignants.findById(enseignantId));
        model.addAttribute("etudiants", etudiants.findByEncadrant(enseignantId));
        model.addAttribute("stages", stages.findByEncadrant(enseignantId));
        return "encadrant/tableau";
    }

    @GetMapping("/{enseignantId}/stages/{stageId}")
    public String suivi(@PathVariable Long enseignantId, @PathVariable Long stageId, Model model) {
        Stage stage = suivi.stageEncadre(enseignantId, stageId);
        model.addAttribute("enseignantId", enseignantId);
        model.addAttribute("stage", stage);
        model.addAttribute("avancement", suivi.avancement(stageId));
        model.addAttribute("reunions", suivi.reunions(stageId));
        model.addAttribute("observations", suivi.observations(stageId));
        model.addAttribute("etapes", suivi.etapes(stageId));
        model.addAttribute("livrables", suivi.livrables(stageId));
        return "encadrant/suivi";
    }

    @PostMapping("/{enseignantId}/stages/{stageId}/reunions")
    public String planifier(@PathVariable Long enseignantId, @PathVariable Long stageId,
                            @Valid ReunionForm form, BindingResult result, RedirectAttributes flash) {
        Actions.executer(flash, result, "Réunion planifiée", () -> suivi.planifierReunion(
                enseignantId, stageId, form.getDateHeure(), form.getLieu(), form.getOrdreDuJour()));
        return SUIVI;
    }

    @PostMapping("/{enseignantId}/stages/{stageId}/reunions/{reunionId}")
    public String modifier(@PathVariable Long enseignantId, @PathVariable Long stageId, @PathVariable Long reunionId,
                           @Valid ReunionForm form, BindingResult result, RedirectAttributes flash) {
        Actions.executer(flash, result, "Réunion modifiée", () -> suivi.modifierReunion(enseignantId, reunionId,
                form.getDateHeure(), form.getLieu(), form.getOrdreDuJour(), form.getCompteRendu()));
        return SUIVI;
    }

    @PostMapping("/{enseignantId}/stages/{stageId}/reunions/{reunionId}/supprimer")
    public String supprimer(@PathVariable Long enseignantId, @PathVariable Long stageId,
                            @PathVariable Long reunionId, RedirectAttributes flash) {
        Actions.executer(flash, "Réunion supprimée", () -> suivi.supprimerReunion(enseignantId, reunionId));
        return SUIVI;
    }

    @PostMapping("/{enseignantId}/stages/{stageId}/observations")
    public String observer(@PathVariable Long enseignantId, @PathVariable Long stageId,
                           @Valid ObservationForm form, BindingResult result, RedirectAttributes flash) {
        Actions.executer(flash, result, "Observation ajoutée", () -> suivi.ajouterObservation(
                enseignantId, stageId, form.getContenu(), form.getRecommandation()));
        return SUIVI;
    }

    @PostMapping("/{enseignantId}/stages/{stageId}/etapes/{etapeId}")
    public String evaluer(@PathVariable Long enseignantId, @PathVariable Long stageId, @PathVariable Long etapeId,
                          @Valid EvaluationForm form, BindingResult result, RedirectAttributes flash) {
        String succes = Boolean.TRUE.equals(form.getValider()) ? "Étape validée" : "Étape refusée";
        Actions.executer(flash, result, succes, () -> suivi.evaluerEtape(
                enseignantId, etapeId, form.getValider(), form.getCommentaire()));
        return SUIVI;
    }
}
