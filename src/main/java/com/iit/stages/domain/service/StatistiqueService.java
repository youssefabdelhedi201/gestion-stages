package com.iit.stages.domain.service;

import com.iit.stages.domain.entity.*;
import com.iit.stages.domain.exception.*;
import com.iit.stages.domain.repository.*;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class StatistiqueService {
    private final StageRepository stages;
    private final EtudiantRepository etudiants;
    private final EtapeProgressionRepository etapes;

    public StatistiqueService(StageRepository stages, EtudiantRepository etudiants, EtapeProgressionRepository etapes) {
        this.stages = stages; this.etudiants = etudiants; this.etapes = etapes;
    }

    public Statistiques calculer() {
        List<Stage> tous = stages.findAll();
        return new Statistiques(
                tous.size(),
                compter(tous, s -> s.getStatut().name()),
                compter(tous, s -> s.getEntreprise().getNom()),
                compter(tous, s -> s.getEtudiant().getEncadrant() == null
                        ? "Non affecté" : s.getEtudiant().getEncadrant().getNomComplet()),
                etudiants.countByEncadrantIsNull(),
                etapes.findByStatut(StatutEtape.DECLAREE).size());
    }

    private Map<String, Long> compter(List<Stage> liste, Function<Stage, String> cle) {
        return liste.stream().collect(Collectors.groupingBy(cle, TreeMap::new, Collectors.counting()));
    }
}
