package com.calisthenics.calisthenics_backend_common.repository;

import com.calisthenics.calisthenics_backend_common.entity.Exercise;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExerciseRepository extends JpaRepository<Exercise, Integer> {

    /**
     * Exercises with the given status, for the admin list filter.
     */
    List<Exercise> findByStatus(Exercise.Status status, Sort sort);

    boolean existsByExerciseNameIgnoreCase(String exerciseName);

    boolean existsByExerciseNameIgnoreCaseAndExerciseIdNot(String exerciseName, Integer exerciseId);
}
