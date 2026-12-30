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

/** Espace de l'étudiant stagiaire. */
@Controller
@RequestMapping("/stagiaire")
public class StagiaireWebController {
    private static final String SUIVI = "redirect:/stagiaire/{etudiantId}/stages/{stageId}";

    private final EtudiantService etudiants;
    private final StageService stages;
    private final SuiviService suivi;

    public StagiaireWebController(EtudiantService etudiants, StageService stages, SuiviService suivi) {
        this.etudiants = etudiants; this.stages = stages; this.suivi = suivi;
    }

    /** L'étudiant connecté arrive dans son propre espace. */
    @GetMapping
    public String monEspace(@AuthenticationPrincipal UtilisateurConnecte moi) {
        return "redirect:/stagiaire/" + moi.getPersonneId();
    }

    @GetMapping("/{etudiantId}")
    public String tableau(@PathVariable Long etudiantId, Model model) {
        model.addAttribute("etudiant", etudiants.findById(etudiantId));
        model.addAttribute("stages", stages.findByEtudiant(etudiantId));
        return "stagiaire/tableau";
    }

    @GetMapping("/{etudiantId}/stages/{stageId}")
    public String suivi(@PathVariable Long etudiantId, @PathVariable Long stageId, Model model) {
        Stage stage = suivi.stageDe(etudiantId, stageId);
        model.addAttribute("etudiantId", etudiantId);
        model.addAttribute("stage", stage);
        model.addAttribute("avancement", suivi.avancement(stageId));
        model.addAttribute("reunions", suivi.reunions(stageId));
        model.addAttribute("observations", suivi.observations(stageId));
        model.addAttribute("etapes", suivi.etapes(stageId));
        model.addAttribute("livrables", suivi.livrables(stageId));
        return "stagiaire/suivi";
    }

    @PostMapping("/{etudiantId}/stages/{stageId}/etapes")
    public String declarer(@PathVariable Long etudiantId, @PathVariable Long stageId,
                           @Valid EtapeForm form, BindingResult result, RedirectAttributes flash) {
        Actions.executer(flash, result, "Avancement déclaré", () -> suivi.declarerAvancement(
                etudiantId, stageId, form.getTitre(), form.getTravaux(), form.getPourcentage()));
        return SUIVI;
    }

    @PostMapping("/{etudiantId}/stages/{stageId}/livrables")
    public String deposer(@PathVariable Long etudiantId, @PathVariable Long stageId,
                          @Valid LivrableForm form, BindingResult result, RedirectAttributes flash) {
        Actions.executer(flash, result, "Livrable déposé", () -> suivi.deposerLivrable(
                etudiantId, stageId, form.getTitre(), form.getLien(), form.getDescription()));
        return SUIVI;
    }
}
