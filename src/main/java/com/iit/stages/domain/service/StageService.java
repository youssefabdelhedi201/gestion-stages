package com.iit.stages.domain.service;

import com.iit.stages.domain.entity.*;
import com.iit.stages.domain.exception.*;
import com.iit.stages.domain.repository.*;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class StageService {
    private final StageRepository stages;
    private final EtudiantService etudiants;
    private final EntrepriseService entreprises;

    public StageService(StageRepository stages, EtudiantService etudiants, EntrepriseService entreprises) {
        this.stages = stages; this.etudiants = etudiants; this.entreprises = entreprises;
    }

    public List<Stage> findAll() {
        return stages.findAll(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "dateDebut"));
    }

    public Stage findById(Long id) {
        return stages.findById(id).orElseThrow(() -> new NotFoundException("Stage " + id + " introuvable"));
    }

    public List<Stage> findByEtudiant(Long etudiantId) { return stages.findByEtudiantIdOrderByDateDebutDesc(etudiantId); }

    public List<Stage> findByEncadrant(Long enseignantId) { return stages.findByEncadrant(enseignantId); }

    @Transactional
    public Stage create(StageData data) {
        Stage stage = new Stage();
        appliquer(stage, data, 0L);
        return stages.save(stage);
    }

    @Transactional
    public Stage update(Long id, StageData data) {
        Stage stage = findById(id);
        appliquer(stage, data, id);
        return stage;
    }

    @Transactional
    public void delete(Long id) { stages.delete(findById(id)); }

    private void appliquer(Stage stage, StageData data, Long stageIgnore) {
        if (data.dateFin().isBefore(data.dateDebut())) {
            throw new BusinessRuleException("La date de fin doit suivre la date de début");
        }
        if (stages.chevauche(data.etudiantId(), data.dateDebut(), data.dateFin(), stageIgnore)) {
            throw new BusinessRuleException("Cet étudiant a déjà un stage sur cette période");
        }
        stage.setSujet(data.sujet());
        stage.setDescription(data.description());
        stage.setDateDebut(data.dateDebut());
        stage.setDateFin(data.dateFin());
        stage.setEtudiant(etudiants.findById(data.etudiantId()));
        stage.setEntreprise(entreprises.findById(data.entrepriseId()));
    }
}
