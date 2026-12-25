package com.iit.stages.web;

import com.iit.stages.domain.entity.StatutStage;
import com.iit.stages.domain.exception.BusinessRuleException;
import com.iit.stages.domain.service.EntrepriseService;
import com.iit.stages.domain.service.EtudiantService;
import com.iit.stages.domain.service.StageService;
import com.iit.stages.web.form.StageForm;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Gestion des stages par l'administrateur. */
@Controller
@RequestMapping("/stages")
public class StageWebController {
    private final StageService service;
    private final EtudiantService etudiants;
    private final EntrepriseService entreprises;

    public StageWebController(StageService service, EtudiantService etudiants, EntrepriseService entreprises) {
        this.service = service; this.etudiants = etudiants; this.entreprises = entreprises;
    }

    /** q = texte recherché ; statut null = tous les statuts. */
    @GetMapping
    public String liste(@RequestParam(defaultValue = "") String q,
                        @RequestParam(required = false) StatutStage statut, Model model) {
        model.addAttribute("stages", service.findAll().stream()
                .filter(s -> Recherche.correspond(q, s.getSujet(), s.getEtudiant().getNomComplet(),
                        s.getEntreprise().getNom()))
                .filter(s -> statut == null || s.getStatut() == statut)
                .toList());
        model.addAttribute("q", q);
        model.addAttribute("statut", statut);
        model.addAttribute("statuts", StatutStage.values());
        return "stages/liste";
    }

    @GetMapping("/nouveau")
    public String nouveau(Model model) {
        model.addAttribute("form", new StageForm());
        return formulaire(model, null);
    }

    @PostMapping
    public String creer(@Valid @ModelAttribute("form") StageForm form, BindingResult result,
                        Model model, RedirectAttributes flash) {
        if (!result.hasErrors()) {
            try {
                service.create(form.versDonnees());
                flash.addFlashAttribute("succes", "Stage ajouté");
                return "redirect:/stages";
            } catch (BusinessRuleException e) {
                result.reject("regle", e.getMessage()); // erreur globale, la saisie est conservée
            }
        }
        return formulaire(model, null);
    }

    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable Long id, Model model) {
        model.addAttribute("form", StageForm.depuis(service.findById(id)));
        return formulaire(model, id);
    }

    @PostMapping("/{id}")
    public String enregistrer(@PathVariable Long id, @Valid @ModelAttribute("form") StageForm form,
                              BindingResult result, Model model, RedirectAttributes flash) {
        if (!result.hasErrors()) {
            try {
                service.update(id, form.versDonnees());
                flash.addFlashAttribute("succes", "Stage modifié");
                return "redirect:/stages";
            } catch (BusinessRuleException e) {
                result.reject("regle", e.getMessage());
            }
        }
        return formulaire(model, id);
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Long id, RedirectAttributes flash) {
        Actions.executer(flash, "Stage et suivi supprimés", () -> service.delete(id));
        return "redirect:/stages";
    }

    /** id null = création, sinon modification. */
    private String formulaire(Model model, Long id) {
        model.addAttribute("id", id);
        // listes déroulantes du formulaire
        model.addAttribute("etudiants", etudiants.findAll());
        model.addAttribute("entreprises", entreprises.findAll());
        return "stages/form";
    }
}
