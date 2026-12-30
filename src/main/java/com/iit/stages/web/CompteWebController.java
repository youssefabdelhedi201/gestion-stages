package com.iit.stages.web;

import com.iit.stages.domain.exception.BusinessRuleException;
import com.iit.stages.domain.service.CompteService;
import com.iit.stages.security.UtilisateurConnecte;
import com.iit.stages.web.form.InscriptionForm;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Connexion et inscription. Le POST /connexion est traite par Spring Security, pas ici. */
@Controller
public class CompteWebController {
    private final CompteService comptes;

    public CompteWebController(CompteService comptes) { this.comptes = comptes; }

    @GetMapping("/connexion")
    public String connexion(@AuthenticationPrincipal UtilisateurConnecte moi) {
        return moi == null ? "compte/connexion" : "redirect:/";
    }

    @GetMapping("/inscription")
    public String inscription(Model model) {
        model.addAttribute("form", new InscriptionForm());
        return "compte/inscription";
    }

    @PostMapping("/inscription")
    public String inscrire(@Valid @ModelAttribute("form") InscriptionForm form, BindingResult result,
                           RedirectAttributes flash) {
        if (form.getMotDePasse() != null && !form.getMotDePasse().equals(form.getConfirmation())) {
            result.rejectValue("confirmation", "confirmation", "Les deux mots de passe sont différents");
        }
        if (!result.hasErrors()) {
            try {
                comptes.inscrire(form.getEmail(), form.getMotDePasse());
                flash.addFlashAttribute("succes", "Compte créé, vous pouvez vous connecter");
                return "redirect:/connexion";
            } catch (BusinessRuleException e) {
                result.reject("regle", e.getMessage());
            }
        }
        return "compte/inscription";
    }

    /** Affichee par SecurityConfig quand le role ne suffit pas (code 403). */
    @RequestMapping("/acces-refuse")
    public String accesRefuse(Model model) {
        model.addAttribute("titre", "Accès refusé");
        model.addAttribute("message", "Votre compte ne permet pas d’ouvrir cette page");
        return "erreur";
    }
}
