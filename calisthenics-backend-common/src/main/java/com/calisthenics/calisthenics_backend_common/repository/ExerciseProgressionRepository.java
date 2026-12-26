package com.calisthenics.calisthenics_backend_common.repository;

import com.calisthenics.calisthenics_backend_common.entity.ExerciseProgression;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExerciseProgressionRepository extends JpaRepository<ExerciseProgression, Integer> {

    /** Exercise progressions with the given status, for the admin list filter. */
    List<ExerciseProgression> findByStatus(ExerciseProgression.Status status, Sort sort);

    boolean existsByExercise_ExerciseIdAndProgression_ProgressionId(Integer exerciseId, Integer progressionId);

    boolean existsByExercise_ExerciseIdAndProgression_ProgressionIdAndExerciseProgressionIdNot(
            Integer exerciseId, Integer progressionId, Integer exerciseProgressionId);

    /** Whether a record with this status already sits at this position in the exercise. */
    boolean existsByExercise_ExerciseIdAndSequenceOrderAndStatus(
            Integer exerciseId, Integer sequenceOrder, ExerciseProgression.Status status);

    boolean existsByExercise_ExerciseIdAndSequenceOrderAndStatusAndExerciseProgressionIdNot(
            Integer exerciseId, Integer sequenceOrder, ExerciseProgression.Status status,
            Integer exerciseProgressionId);
}
