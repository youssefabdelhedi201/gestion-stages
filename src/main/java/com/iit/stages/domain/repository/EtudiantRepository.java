package com.iit.stages.domain.repository;

import com.iit.stages.domain.entity.Etudiant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EtudiantRepository extends JpaRepository<Etudiant, Long> {
    boolean existsByEmailAndIdNot(String email, Long id);
    Optional<Etudiant> findByEmail(String email);
    boolean existsByEmail(String email);
    boolean existsByMatricule(String matricule);
    boolean existsByMatriculeAndIdNot(String matricule, Long id);
    boolean existsByEncadrantId(Long enseignantId);
    List<Etudiant> findByEncadrantIdOrderByNom(Long enseignantId);
    long countByEncadrantIsNull();
}
