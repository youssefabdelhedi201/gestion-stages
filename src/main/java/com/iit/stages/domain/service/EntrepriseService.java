package com.iit.stages.domain.service;

import com.iit.stages.domain.entity.*;
import com.iit.stages.domain.exception.*;
import com.iit.stages.domain.repository.*;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class EntrepriseService {
    private final EntrepriseRepository entreprises;
    private final StageRepository stages;

    public EntrepriseService(EntrepriseRepository entreprises, StageRepository stages) {
        this.entreprises = entreprises; this.stages = stages;
    }

    public List<Entreprise> findAll() { return entreprises.findAll(org.springframework.data.domain.Sort.by("nom")); }

    public Entreprise findById(Long id) {
        return entreprises.findById(id).orElseThrow(() -> new NotFoundException("Entreprise " + id + " introuvable"));
    }

    @Transactional
    public Entreprise create(Entreprise e) {
        if (entreprises.existsByNomIgnoreCase(e.getNom())) throw new BusinessRuleException("Cette entreprise existe déjà");
        e.setId(null);
        return entreprises.save(e);
    }

    @Transactional
    public Entreprise update(Long id, Entreprise data) {
        Entreprise e = findById(id);
        if (entreprises.existsByNomIgnoreCaseAndIdNot(data.getNom(), id)) throw new BusinessRuleException("Cette entreprise existe déjà");
        e.setNom(data.getNom());
        e.setSecteur(data.getSecteur());
        e.setVille(data.getVille());
        e.setEmail(data.getEmail());
        e.setTelephone(data.getTelephone());
        return e;
    }

    @Transactional
    public void delete(Long id) {
        Entreprise e = findById(id);
        if (stages.existsByEntrepriseId(id)) {
            throw new BusinessRuleException(e.getNom() + " accueille des stages et ne peut pas être supprimée");
        }
        entreprises.delete(e);
    }
}
