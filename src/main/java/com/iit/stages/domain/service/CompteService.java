package com.iit.stages.domain.service;

import com.iit.stages.domain.entity.*;
import com.iit.stages.domain.exception.BusinessRuleException;
import com.iit.stages.domain.repository.*;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Comptes de connexion. L inscription ne donne jamais le role ADMIN. */
@Service
@Transactional(readOnly = true)
public class CompteService {
    private static final int LIMITE_BCRYPT = 72; // BCrypt refuse au-dela de 72 octets

    private final UtilisateurRepository comptes;
    private final EtudiantRepository etudiants;
    private final EnseignantRepository enseignants;
    private final PasswordEncoder encodeur;

    public CompteService(UtilisateurRepository comptes, EtudiantRepository etudiants,
                         EnseignantRepository enseignants, PasswordEncoder encodeur) {
        this.comptes = comptes; this.etudiants = etudiants; this.enseignants = enseignants; this.encodeur = encodeur;
    }

    public Optional<Utilisateur> findByEmail(String email) { return comptes.findByEmail(email); }

    /** L email doit etre celui d un enseignant ou d un etudiant deja ajoute par l administrateur : il fixe le role. */
    @Transactional
    public Utilisateur inscrire(String email, String motDePasse) {
        if (comptes.existsByEmail(email)) throw new BusinessRuleException("Un compte existe déjà pour cet email");
        Optional<Enseignant> enseignant = enseignants.findByEmail(email);
        if (enseignant.isPresent()) return comptes.save(Utilisateur.de(enseignant.get(), hacher(motDePasse)));
        Etudiant etudiant = etudiants.findByEmail(email).orElseThrow(() -> new BusinessRuleException(
                "Email inconnu : l’administrateur doit d’abord vous ajouter"));
        return comptes.save(Utilisateur.de(etudiant, hacher(motDePasse)));
    }

    /** Appele au demarrage : cree l administrateur seulement s il n en existe aucun. */
    @Transactional
    public void creerAdministrateur(String email, String motDePasse) {
        if (!comptes.existsByRole(Role.ADMIN)) comptes.save(Utilisateur.administrateur(email, hacher(motDePasse)));
    }

    private String hacher(String motDePasse) {
        if (motDePasse.getBytes(StandardCharsets.UTF_8).length > LIMITE_BCRYPT) {
            throw new BusinessRuleException("Mot de passe trop long");
        }
        return encodeur.encode(motDePasse);
    }
}
