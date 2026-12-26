package com.calisthenics.calisthenics_backend_common.repository;

import com.calisthenics.calisthenics_backend_common.entity.Progression;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProgressionRepository extends JpaRepository<Progression, Integer> {

    /** Progressions with the given status. */
    List<Progression> findByStatus(Progression.Status status, Sort sort);

    /** The oldest progression with this name, so exercises can share a step such as "Dead hang". */
    Optional<Progression> findFirstByProgressionNameIgnoreCaseOrderByProgressionId(String progressionName);
}
