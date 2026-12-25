package com.iit.stages.web;

import com.iit.stages.domain.exception.BusinessRuleException;
import com.iit.stages.domain.service.EnseignantService;
import com.iit.stages.domain.service.EtudiantService;
import com.iit.stages.web.form.EtudiantForm;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Gestion des étudiants par l'administrateur. */
@Controller
@RequestMapping("/etudiants")
public class EtudiantWebController {
    private final EtudiantService service;
    private final EnseignantService enseignants;

    public EtudiantWebController(EtudiantService service, EnseignantService enseignants) {
        this.service = service; this.enseignants = enseignants;
    }

    /** q = texte recherché ; sansEncadrant = seulement les étudiants à affecter. */
    @GetMapping
    public String liste(@RequestParam(defaultValue = "") String q,
                        @RequestParam(defaultValue = "false") boolean sansEncadrant, Model model) {
        model.addAttribute("etudiants", service.findAll().stream()
                .filter(e -> Recherche.correspond(q, e.getMatricule(), e.getNomComplet(), e.getEmail(), e.getFiliere()))
                .filter(e -> !sansEncadrant || e.getEncadrant() == null)
                .toList());
        model.addAttribute("q", q);
        model.addAttribute("sansEncadrant", sansEncadrant);
        model.addAttribute("enseignants", enseignants.findAll());
        return "etudiants/liste";
    }

    @GetMapping("/nouveau")
    public String nouveau(Model model) {
        model.addAttribute("form", new EtudiantForm());
        return formulaire(model, null);
    }

    @PostMapping
    public String creer(@Valid @ModelAttribute("form") EtudiantForm form, BindingResult result,
                        Model model, RedirectAttributes flash) {
        if (!result.hasErrors()) {
            try {
                service.create(form.versEntite());
                flash.addFlashAttribute("succes", "Étudiant ajouté");
                return "redirect:/etudiants";
            } catch (BusinessRuleException e) {
                result.reject("regle", e.getMessage()); // erreur globale, la saisie est conservée
            }
        }
        return formulaire(model, null);
    }

    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable Long id, Model model) {
        model.addAttribute("form", EtudiantForm.depuis(service.findById(id)));
        return formulaire(model, id);
    }

    @PostMapping("/{id}")
    public String enregistrer(@PathVariable Long id, @Valid @ModelAttribute("form") EtudiantForm form,
                              BindingResult result, Model model, RedirectAttributes flash) {
        if (!result.hasErrors()) {
            try {
                service.update(id, form.versEntite());
                flash.addFlashAttribute("succes", "Étudiant modifié");
                return "redirect:/etudiants";
            } catch (BusinessRuleException e) {
                result.reject("regle", e.getMessage());
            }
        }
        return formulaire(model, id);
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Long id, RedirectAttributes flash) {
        Actions.executer(flash, "Étudiant supprimé", () -> service.delete(id));
        return "redirect:/etudiants";
    }

    /** Affecte un encadrant à l'étudiant ; enseignantId vide = retirer l'affectation. */
    @PostMapping("/{id}/encadrant")
    public String affecter(@PathVariable Long id, @RequestParam(required = false) Long enseignantId,
                           RedirectAttributes flash) {
        String succes = enseignantId == null ? "Affectation retirée" : "Encadrant affecté";
        Actions.executer(flash, succes, () -> service.affecterEncadrant(id, enseignantId));
        return "redirect:/etudiants";
    }

    /** id null = création, sinon modification. */
    private String formulaire(Model model, Long id) {
        model.addAttribute("id", id);
        return "etudiants/form";
    }
}
