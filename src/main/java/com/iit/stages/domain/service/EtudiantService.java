package com.iit.stages.domain.service;

import com.iit.stages.domain.entity.*;
import com.iit.stages.domain.exception.*;
import com.iit.stages.domain.repository.*;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class EtudiantService {
    private final EtudiantRepository etudiants;
    private final EnseignantRepository enseignants;
    private final StageRepository stages;
    private final UtilisateurRepository comptes;

    public EtudiantService(EtudiantRepository etudiants, EnseignantRepository enseignants, StageRepository stages,
                           UtilisateurRepository comptes) {
        this.etudiants = etudiants; this.enseignants = enseignants; this.stages = stages; this.comptes = comptes;
    }

    public List<Etudiant> findAll() { return etudiants.findAll(org.springframework.data.domain.Sort.by("nom", "prenom")); }

    public Etudiant findById(Long id) {
        return etudiants.findById(id).orElseThrow(() -> new NotFoundException("Étudiant " + id + " introuvable"));
    }

    public List<Etudiant> findByEncadrant(Long enseignantId) {
        return etudiants.findByEncadrantIdOrderByNom(enseignantId);
    }

    @Transactional
    public Etudiant create(Etudiant e) {
        if (etudiants.existsByEmail(e.getEmail())) throw new BusinessRuleException("Cet email est déjà utilisé");
        if (etudiants.existsByMatricule(e.getMatricule())) throw new BusinessRuleException("Ce matricule est déjà utilisé");
        e.setId(null);
        e.setEncadrant(null);
        return etudiants.save(e);
    }

    @Transactional
    public Etudiant update(Long id, Etudiant data) {
        Etudiant e = findById(id);
        if (etudiants.existsByEmailAndIdNot(data.getEmail(), id)) throw new BusinessRuleException("Cet email est déjà utilisé");
        if (etudiants.existsByMatriculeAndIdNot(data.getMatricule(), id)) throw new BusinessRuleException("Ce matricule est déjà utilisé");
        // le compte de connexion garde le meme email
        comptes.findByEtudiantId(id).ifPresent(c -> {
            if (comptes.existsByEmailAndIdNot(data.getEmail(), c.getId())) throw new BusinessRuleException("Cet email est déjà utilisé");
            c.setEmail(data.getEmail());
        });
        e.setNom(data.getNom());
        e.setPrenom(data.getPrenom());
        e.setEmail(data.getEmail());
        e.setMatricule(data.getMatricule());
        e.setFiliere(data.getFiliere());
        return e; // entite geree : Hibernate fait l'UPDATE au commit
    }

    /** enseignantId null = retirer l'affectation. */
    @Transactional
    public Etudiant affecterEncadrant(Long etudiantId, Long enseignantId) {
        Etudiant e = findById(etudiantId);
        e.setEncadrant(enseignantId == null ? null : enseignants.findById(enseignantId)
                .orElseThrow(() -> new NotFoundException("Enseignant " + enseignantId + " introuvable")));
        return e;
    }

    @Transactional
    public void delete(Long id) {
        Etudiant e = findById(id);
        if (stages.existsByEtudiantId(id)) {
            throw new BusinessRuleException(e.getNomComplet() + " a un stage : supprimez d'abord le stage");
        }
        comptes.findByEtudiantId(id).ifPresent(comptes::delete);
        etudiants.delete(e);
    }
}
