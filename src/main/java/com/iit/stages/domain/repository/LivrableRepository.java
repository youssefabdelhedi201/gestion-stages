package com.iit.stages.domain.repository;

import com.iit.stages.domain.entity.Livrable;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LivrableRepository extends JpaRepository<Livrable, Long> {
    List<Livrable> findByStageIdOrderByIdDesc(Long stageId);
}
