package com.iit.stages.web;

import com.iit.stages.domain.exception.BusinessRuleException;
import com.iit.stages.domain.service.EnseignantService;
import com.iit.stages.web.form.EnseignantForm;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Gestion des enseignants par l'administrateur. */
@Controller
@RequestMapping("/enseignants")
public class EnseignantWebController {
    private final EnseignantService service;

    public EnseignantWebController(EnseignantService service) { this.service = service; }

    @GetMapping
    public String liste(Model model) {
        model.addAttribute("enseignants", service.findAll());
        return "enseignants/liste";
    }

    @GetMapping("/nouveau")
    public String nouveau(Model model) {
        model.addAttribute("form", new EnseignantForm());
        return formulaire(model, null);
    }

    @PostMapping
    public String creer(@Valid @ModelAttribute("form") EnseignantForm form, BindingResult result,
                        Model model, RedirectAttributes flash) {
        if (!result.hasErrors()) {
            try {
                service.create(form.versEntite());
                flash.addFlashAttribute("succes", "Enseignant ajouté");
                return "redirect:/enseignants";
            } catch (BusinessRuleException e) {
                result.reject("regle", e.getMessage()); // erreur globale, la saisie est conservée
            }
        }
        return formulaire(model, null);
    }

    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable Long id, Model model) {
        model.addAttribute("form", EnseignantForm.depuis(service.findById(id)));
        return formulaire(model, id);
    }

    @PostMapping("/{id}")
    public String enregistrer(@PathVariable Long id, @Valid @ModelAttribute("form") EnseignantForm form,
                              BindingResult result, Model model, RedirectAttributes flash) {
        if (!result.hasErrors()) {
            try {
                service.update(id, form.versEntite());
                flash.addFlashAttribute("succes", "Enseignant modifié");
                return "redirect:/enseignants";
            } catch (BusinessRuleException e) {
                result.reject("regle", e.getMessage());
            }
        }
        return formulaire(model, id);
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Long id, RedirectAttributes flash) {
        Actions.executer(flash, "Enseignant supprimé", () -> service.delete(id));
        return "redirect:/enseignants";
    }

    /** id null = création, sinon modification. */
    private String formulaire(Model model, Long id) {
        model.addAttribute("id", id);
        return "enseignants/form";
    }
}
