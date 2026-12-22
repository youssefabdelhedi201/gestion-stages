package com.iit.stages.web;

import com.iit.stages.domain.exception.BusinessRuleException;
import java.util.stream.Collectors;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Exécute une action puis prépare le message flash affiché après la redirection. */
final class Actions {
    private Actions() {}

    /** Pour les suppressions : une règle métier violée devient un message rouge. */
    static void executer(RedirectAttributes flash, String succes, Runnable action) {
        try {
            action.run();
            flash.addFlashAttribute("succes", succes);
        } catch (BusinessRuleException e) {
            flash.addFlashAttribute("erreur", e.getMessage());
        }
    }

    /** Pour les formulaires du suivi : même principe, mais on vérifie d'abord la saisie. */
    static void executer(RedirectAttributes flash, BindingResult saisie, String succes, Runnable action) {
        if (saisie.hasErrors()) {
            flash.addFlashAttribute("erreur", saisie.getFieldErrors().stream()
                    .map(f -> f.isBindingFailure() ? "Valeur invalide : " + f.getField() : f.getDefaultMessage())
                    .collect(Collectors.joining(" · ")));
            return;
        }
        executer(flash, succes, action);
    }
}
