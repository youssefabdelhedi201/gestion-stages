package com.iit.stages.domain.repository;

import com.iit.stages.domain.entity.Role;
import com.iit.stages.domain.entity.Utilisateur;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {
    Optional<Utilisateur> findByEmail(String email);
    Optional<Utilisateur> findByEtudiantId(Long etudiantId);
    Optional<Utilisateur> findByEnseignantId(Long enseignantId);
    boolean existsByEmail(String email);
    boolean existsByEmailAndIdNot(String email, Long id);
    boolean existsByRole(Role role);
}
