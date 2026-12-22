package com.iit.stages.domain.repository;

import com.iit.stages.domain.entity.Reunion;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReunionRepository extends JpaRepository<Reunion, Long> {
    List<Reunion> findByStageIdOrderByDateHeureDesc(Long stageId);
}
