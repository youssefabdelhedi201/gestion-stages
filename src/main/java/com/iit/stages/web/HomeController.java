package com.iit.stages.web;

import com.iit.stages.domain.service.StatistiqueService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** Tableau de bord de l'administrateur. */
@Controller
public class HomeController {
    private final StatistiqueService statistiques;

    public HomeController(StatistiqueService statistiques) { this.statistiques = statistiques; }

    @GetMapping("/")
    public String accueil(Model model) {
        model.addAttribute("stats", statistiques.calculer());
        return "index";
    }
}
