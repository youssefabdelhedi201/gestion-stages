package com.iit.stages.domain.repository;

import com.iit.stages.domain.entity.Observation;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ObservationRepository extends JpaRepository<Observation, Long> {
    List<Observation> findByStageIdOrderByIdDesc(Long stageId);
}
