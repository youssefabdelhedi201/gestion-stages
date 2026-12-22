package com.iit.stages.domain.repository;

import com.iit.stages.domain.entity.Stage;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StageRepository extends JpaRepository<Stage, Long> {
    List<Stage> findByEtudiantIdOrderByDateDebutDesc(Long etudiantId);
    boolean existsByEtudiantId(Long etudiantId);
    boolean existsByEntrepriseId(Long entrepriseId);

    @Query("select s from Stage s where s.etudiant.encadrant.id = :enseignantId order by s.dateDebut desc")
    List<Stage> findByEncadrant(Long enseignantId);

    /** Vrai si l etudiant a deja un autre stage qui chevauche la periode. */
    @Query("""
            select count(s) > 0 from Stage s
            where s.etudiant.id = :etudiantId and s.id <> :stageIgnore
              and s.dateDebut <= :fin and s.dateFin >= :debut""")
    boolean chevauche(Long etudiantId, LocalDate debut, LocalDate fin, Long stageIgnore);
}
