package com.iit.stages.web;

import com.iit.stages.domain.exception.BusinessRuleException;
import com.iit.stages.domain.service.EntrepriseService;
import com.iit.stages.web.form.EntrepriseForm;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Gestion des entreprises par l'administrateur. */
@Controller
@RequestMapping("/entreprises")
public class EntrepriseWebController {
    private final EntrepriseService service;

    public EntrepriseWebController(EntrepriseService service) { this.service = service; }

    @GetMapping
    public String liste(Model model) {
        model.addAttribute("entreprises", service.findAll());
        return "entreprises/liste";
    }

    @GetMapping("/nouveau")
    public String nouveau(Model model) {
        model.addAttribute("form", new EntrepriseForm());
        return formulaire(model, null);
    }

    @PostMapping
    public String creer(@Valid @ModelAttribute("form") EntrepriseForm form, BindingResult result,
                        Model model, RedirectAttributes flash) {
        if (!result.hasErrors()) {
            try {
                service.create(form.versEntite());
                flash.addFlashAttribute("succes", "Entreprise ajoutée");
                return "redirect:/entreprises";
            } catch (BusinessRuleException e) {
                result.reject("regle", e.getMessage()); // erreur globale, la saisie est conservée
            }
        }
        return formulaire(model, null);
    }

    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable Long id, Model model) {
        model.addAttribute("form", EntrepriseForm.depuis(service.findById(id)));
        return formulaire(model, id);
    }

    @PostMapping("/{id}")
    public String enregistrer(@PathVariable Long id, @Valid @ModelAttribute("form") EntrepriseForm form,
                              BindingResult result, Model model, RedirectAttributes flash) {
        if (!result.hasErrors()) {
            try {
                service.update(id, form.versEntite());
                flash.addFlashAttribute("succes", "Entreprise modifiée");
                return "redirect:/entreprises";
            } catch (BusinessRuleException e) {
                result.reject("regle", e.getMessage());
            }
        }
        return formulaire(model, id);
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Long id, RedirectAttributes flash) {
        Actions.executer(flash, "Entreprise supprimée", () -> service.delete(id));
        return "redirect:/entreprises";
    }

    /** id null = création, sinon modification. */
    private String formulaire(Model model, Long id) {
        model.addAttribute("id", id);
        return "entreprises/form";
    }
}
