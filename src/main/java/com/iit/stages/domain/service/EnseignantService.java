package com.iit.stages.domain.service;

import com.iit.stages.domain.entity.*;
import com.iit.stages.domain.exception.*;
import com.iit.stages.domain.repository.*;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class EnseignantService {
    private final EnseignantRepository enseignants;
    private final EtudiantRepository etudiants;
    private final UtilisateurRepository comptes;

    public EnseignantService(EnseignantRepository enseignants, EtudiantRepository etudiants,
                             UtilisateurRepository comptes) {
        this.enseignants = enseignants; this.etudiants = etudiants; this.comptes = comptes;
    }

    public List<Enseignant> findAll() { return enseignants.findAll(org.springframework.data.domain.Sort.by("nom", "prenom")); }

    public Enseignant findById(Long id) {
        return enseignants.findById(id).orElseThrow(() -> new NotFoundException("Enseignant " + id + " introuvable"));
    }

    @Transactional
    public Enseignant create(Enseignant e) {
        if (enseignants.existsByEmail(e.getEmail())) throw new BusinessRuleException("Cet email est déjà utilisé");
        e.setId(null);
        return enseignants.save(e);
    }

    @Transactional
    public Enseignant update(Long id, Enseignant data) {
        Enseignant e = findById(id);
        if (enseignants.existsByEmailAndIdNot(data.getEmail(), id)) throw new BusinessRuleException("Cet email est déjà utilisé");
        // le compte de connexion garde le meme email
        comptes.findByEnseignantId(id).ifPresent(c -> {
            if (comptes.existsByEmailAndIdNot(data.getEmail(), c.getId())) throw new BusinessRuleException("Cet email est déjà utilisé");
            c.setEmail(data.getEmail());
        });
        e.setNom(data.getNom());
        e.setPrenom(data.getPrenom());
        e.setEmail(data.getEmail());
        e.setDepartement(data.getDepartement());
        return e;
    }

    @Transactional
    public void delete(Long id) {
        Enseignant e = findById(id);
        if (etudiants.existsByEncadrantId(id)) {
            throw new BusinessRuleException(e.getNomComplet() + " encadre des étudiants : réaffectez-les d'abord");
        }
        comptes.findByEnseignantId(id).ifPresent(comptes::delete);
        enseignants.delete(e);
    }
}
