package com.calisthenics.calisthenics_backend_admin.service;

import com.calisthenics.calisthenics_backend_common.dto.CreateExerciseDto;
import com.calisthenics.calisthenics_backend_common.dto.ExerciseDto;
import com.calisthenics.calisthenics_backend_common.dto.UpdateExerciseDto;
import com.calisthenics.calisthenics_backend_common.entity.Exercise;
import com.calisthenics.calisthenics_backend_common.entity.User;
import com.calisthenics.calisthenics_backend_common.repository.ExerciseRepository;
import com.calisthenics.calisthenics_backend_common.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ExerciseService {

    private final ExerciseRepository exerciseRepository;
    private final UserRepository userRepository;

    /**
     * Creates an active exercise. Throws 409 if an exercise with the same name exists.
     */
    @Transactional
    public ExerciseDto createExercise(CreateExerciseDto request, String adminEmail) {
        String name = request.getExerciseName().trim();
        if (exerciseRepository.existsByExerciseNameIgnoreCase(name)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An exercise with this name already exists");
        }

        Exercise exercise = Exercise.builder()
                .exerciseName(name)
                .exerciseDescription(blankToNull(request.getExerciseDescription()))
                .exerciseDifficulty(request.getExerciseDifficulty())
                .exerciseImage(emptyToNull(request.getExerciseImage()))
                .status(Exercise.Status.Active)
                .createdBy(adminId(adminEmail))
                .build();

        return toDto(exerciseRepository.save(exercise));
    }

    /**
     * All exercises, or only those with the given status.
     */
    @Transactional(readOnly = true)
    public List<ExerciseDto> getExercises(Exercise.Status status) {
        Sort sort = Sort.by("exerciseName", "exerciseId");
        List<Exercise> exercises = status == null
                ? exerciseRepository.findAll(sort)
                : exerciseRepository.findByStatus(status, sort);
        return exercises.stream().map(ExerciseService::toDto).toList();
    }

    @Transactional(readOnly = true)
    public ExerciseDto getExercise(Integer id) {
        return toDto(findExercise(id));
    }

    /**
     * Replaces the editable fields of an exercise. Status is not changed here.
     * Throws 404 if the exercise does not exist, 409 if another exercise has the name.
     */
    @Transactional
    public ExerciseDto updateExercise(Integer id, UpdateExerciseDto request, String adminEmail) {
        Exercise exercise = findExercise(id);
        String name = request.getExerciseName().trim();
        if (exerciseRepository.existsByExerciseNameIgnoreCaseAndExerciseIdNot(name, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An exercise with this name already exists");
        }

        exercise.setExerciseName(name);
        exercise.setExerciseDescription(blankToNull(request.getExerciseDescription()));
        exercise.setExerciseDifficulty(request.getExerciseDifficulty());
        // The form re-sends the current image when it is not replaced
        exercise.setExerciseImage(emptyToNull(request.getExerciseImage()));
        exercise.setModifiedBy(adminId(adminEmail));

        // Flush so @PreUpdate has set MODIFIED_AT before the response is built
        return toDto(exerciseRepository.saveAndFlush(exercise));
    }

    /**
     * Soft delete: marks the exercise Inactive. The row and its progressions are never removed.
     */
    @Transactional
    public ExerciseDto deactivateExercise(Integer id, String adminEmail) {
        return setStatus(id, Exercise.Status.Inactive, adminEmail);
    }

    @Transactional
    public ExerciseDto activateExercise(Integer id, String adminEmail) {
        return setStatus(id, Exercise.Status.Active, adminEmail);
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private Exercise findExercise(Integer id) {
        return exerciseRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Exercise not found"));
    }

    private ExerciseDto setStatus(Integer id, Exercise.Status status, String adminEmail) {
        Exercise exercise = findExercise(id);
        exercise.setStatus(status);
        exercise.setModifiedBy(adminId(adminEmail));
        return toDto(exerciseRepository.saveAndFlush(exercise));
    }

    /** USER_ID of the logged-in admin, for CREATED_BY / MODIFIED_BY. */
    private Integer adminId(String adminEmail) {
        return userRepository.findByUserEmail(adminEmail)
                .map(User::getUserId)
                .orElse(null);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static byte[] emptyToNull(byte[] value) {
        return value == null || value.length == 0 ? null : value;
    }

    private static ExerciseDto toDto(Exercise exercise) {
        return ExerciseDto.builder()
                .exerciseId(exercise.getExerciseId())
                .exerciseName(exercise.getExerciseName())
                .exerciseDescription(exercise.getExerciseDescription())
                .exerciseDifficulty(exercise.getExerciseDifficulty())
                .exerciseImage(exercise.getExerciseImage())
                .status(exercise.getStatus())
                .createdAt(exercise.getCreatedAt())
                .createdBy(exercise.getCreatedBy())
                .modifiedAt(exercise.getModifiedAt())
                .modifiedBy(exercise.getModifiedBy())
                .build();
    }
}
