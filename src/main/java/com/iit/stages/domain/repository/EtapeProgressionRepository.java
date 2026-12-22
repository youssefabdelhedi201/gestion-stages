package com.iit.stages.domain.repository;

import com.iit.stages.domain.entity.EtapeProgression;
import com.iit.stages.domain.entity.StatutEtape;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EtapeProgressionRepository extends JpaRepository<EtapeProgression, Long> {
    List<EtapeProgression> findByStageIdOrderByIdDesc(Long stageId);
    List<EtapeProgression> findByStatut(StatutEtape statut);
}
