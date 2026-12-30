package com.iit.stages.domain.config;

import com.iit.stages.domain.entity.*;
import com.iit.stages.domain.service.*;
import java.time.LocalDate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Donnees de demonstration au premier demarrage (desactive dans les tests). */
@Component
@Profile("!test")
public class DataSeeder implements CommandLineRunner {
    private final EnseignantService enseignants;
    private final EtudiantService etudiants;
    private final EntrepriseService entreprises;
    private final StageService stages;
    private final SuiviService suivi;
    private final CompteService comptes;
    private final String adminEmail;
    private final String adminMotDePasse;
    private final String demoMotDePasse;

    public DataSeeder(EnseignantService enseignants, EtudiantService etudiants, EntrepriseService entreprises,
                      StageService stages, SuiviService suivi, CompteService comptes,
                      @Value("${app.admin.email}") String adminEmail,
                      @Value("${app.admin.mot-de-passe}") String adminMotDePasse,
                      @Value("${app.demo.mot-de-passe}") String demoMotDePasse) {
        this.enseignants = enseignants; this.etudiants = etudiants; this.entreprises = entreprises;
        this.stages = stages; this.suivi = suivi; this.comptes = comptes;
        this.adminEmail = adminEmail; this.adminMotDePasse = adminMotDePasse; this.demoMotDePasse = demoMotDePasse;
    }

    @Override
    public void run(String... args) {
        comptes.creerAdministrateur(adminEmail, adminMotDePasse);
        if (!enseignants.findAll().isEmpty()) return;
        Enseignant sami = enseignants.create(new Enseignant("Trabelsi", "Sami", "sami.trabelsi@example.com", "Informatique"));
        enseignants.create(new Enseignant("Gharbi", "Leila", "leila.gharbi@example.com", "Réseaux"));

        Etudiant youssef = etudiants.create(new Etudiant("ET001", "Abdelhedi", "Youssef", "youssef@example.com", "ARSI"));
        Etudiant firas = etudiants.create(new Etudiant("ET002", "Bech", "Firas", "firas@example.com", "ARSI"));
        etudiants.create(new Etudiant("ET003", "Mtibaa", "Mohammed Aziz", "aziz@example.com", "ARSI"));
        etudiants.affecterEncadrant(youssef.getId(), sami.getId());
        etudiants.affecterEncadrant(firas.getId(), sami.getId());

        Entreprise soft = entreprises.create(new Entreprise("SoftSfax", "Logiciel", "Sfax", "rh@softsfax.example.com", "74000000"));
        Entreprise net = entreprises.create(new Entreprise("NetPlus", "Réseaux", "Tunis", "rh@netplus.example.com", "71000000"));

        LocalDate today = LocalDate.now();
        Stage s = stages.create(new StageData("Application de gestion de stock", "Spring Boot et React",
                today.minusDays(30), today.plusDays(60), youssef.getId(), soft.getId()));
        stages.create(new StageData("Supervision réseau", "Tableau de bord Grafana",
                today.plusDays(10), today.plusDays(100), firas.getId(), net.getId()));

        suivi.planifierReunion(sami.getId(), s.getId(), today.plusDays(7).atTime(10, 0),
                "Bureau B12", "Point sur la conception");
        suivi.ajouterObservation(sami.getId(), s.getId(), "Bon démarrage", "Compléter le diagramme de classes");
        var etape = suivi.declarerAvancement(youssef.getId(), s.getId(), "Analyse des besoins", "Cahier des charges rédigé", 20);
        suivi.evaluerEtape(sami.getId(), etape.getId(), true, "Validé");
        suivi.declarerAvancement(youssef.getId(), s.getId(), "Conception UML", "Diagrammes de classes", 40);
        suivi.deposerLivrable(youssef.getId(), s.getId(), "Code source", "https://github.com/example/stock", "Dépôt Git");

        // deux comptes de demonstration ; Leila, Firas et Aziz peuvent s inscrire
        comptes.inscrire(sami.getEmail(), demoMotDePasse);
        comptes.inscrire(youssef.getEmail(), demoMotDePasse);
    }
}
