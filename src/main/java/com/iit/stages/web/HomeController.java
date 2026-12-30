package com.iit.stages.web;

import com.iit.stages.domain.service.StatistiqueService;
import com.iit.stages.security.UtilisateurConnecte;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** Page d'accueil : tableau de bord pour l'administrateur, espace personnel pour les autres. */
@Controller
public class HomeController {
    private final StatistiqueService statistiques;

    public HomeController(StatistiqueService statistiques) { this.statistiques = statistiques; }

    @GetMapping("/")
    public String accueil(@AuthenticationPrincipal UtilisateurConnecte moi, Model model) {
        switch (moi.getRole()) {
            case ENSEIGNANT: return "redirect:/encadrant";
            case ETUDIANT: return "redirect:/stagiaire";
            default: break;
        }
        model.addAttribute("stats", statistiques.calculer());
        return "index";
    }
}
