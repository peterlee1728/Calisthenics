package com.calisthenics.calisthenics_backend_admin.service;

import com.calisthenics.calisthenics_backend_common.dto.CreateExerciseProgressionDto;
import com.calisthenics.calisthenics_backend_common.dto.ExerciseProgressionDto;
import com.calisthenics.calisthenics_backend_common.dto.UpdateExerciseProgressionDto;
import com.calisthenics.calisthenics_backend_common.entity.Exercise;
import com.calisthenics.calisthenics_backend_common.entity.ExerciseProgression;
import com.calisthenics.calisthenics_backend_common.entity.Progression;
import com.calisthenics.calisthenics_backend_common.entity.User;
import com.calisthenics.calisthenics_backend_common.repository.ExerciseProgressionRepository;
import com.calisthenics.calisthenics_backend_common.repository.ExerciseRepository;
import com.calisthenics.calisthenics_backend_common.repository.ProgressionRepository;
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
public class ExerciseProgressionService {

    private final ExerciseProgressionRepository exerciseProgressionRepository;
    private final ExerciseRepository exerciseRepository;
    private final ProgressionRepository progressionRepository;
    private final UserRepository userRepository;

    /**
     * Creates an active exercise progression, adding the named progression if it is new.
     * Throws 404 if the exercise does not exist, 409 if the exercise already has that progression or
     * an active one at that sequence order.
     */
    @Transactional
    public ExerciseProgressionDto createExerciseProgression(CreateExerciseProgressionDto request,
                                                            String adminEmail) {
        Exercise exercise = findExercise(request.getExerciseId());
        Progression progression = findOrCreateProgression(request.getProgressionName(), adminEmail);
        if (exerciseProgressionRepository.existsByExercise_ExerciseIdAndProgression_ProgressionId(
                request.getExerciseId(), progression.getProgressionId())) {
            throw duplicate();
        }
        if (exerciseProgressionRepository.existsByExercise_ExerciseIdAndSequenceOrderAndStatus(
                request.getExerciseId(), request.getSequenceOrder(), ExerciseProgression.Status.Active)) {
            throw sequenceTaken(request.getSequenceOrder());
        }

        ExerciseProgression exerciseProgression = ExerciseProgression.builder()
                .exercise(exercise)
                .progression(progression)
                .sequenceOrder(request.getSequenceOrder())
                .status(ExerciseProgression.Status.Active)
                .createdBy(adminId(adminEmail))
                .build();

        return toDto(exerciseProgressionRepository.save(exerciseProgression));
    }

    /**
     * All exercise progressions, or only those with the given status.
     */
    @Transactional(readOnly = true)
    public List<ExerciseProgressionDto> getExerciseProgressions(ExerciseProgression.Status status) {
        Sort sort = Sort.by("exercise.exerciseId", "sequenceOrder", "exerciseProgressionId");
        List<ExerciseProgression> items = status == null
                ? exerciseProgressionRepository.findAll(sort)
                : exerciseProgressionRepository.findByStatus(status, sort);
        return items.stream().map(ExerciseProgressionService::toDto).toList();
    }

    @Transactional(readOnly = true)
    public ExerciseProgressionDto getExerciseProgression(Integer id) {
        return toDto(findExerciseProgression(id));
    }

    /**
     * Replaces the editable fields. Status is not changed here.
     * Throws 404 if the record or exercise does not exist, 409 on a duplicate pair.
     */
    @Transactional
    public ExerciseProgressionDto updateExerciseProgression(Integer id, UpdateExerciseProgressionDto request,
                                                            String adminEmail) {
        ExerciseProgression exerciseProgression = findExerciseProgression(id);
        Exercise exercise = findExercise(request.getExerciseId());
        Progression progression = findOrCreateProgression(request.getProgressionName(), adminEmail);
        if (exerciseProgressionRepository
                .existsByExercise_ExerciseIdAndProgression_ProgressionIdAndExerciseProgressionIdNot(
                        request.getExerciseId(), progression.getProgressionId(), id)) {
            throw duplicate();
        }
        // An inactive record holds no position; it is checked when reactivated
        if (exerciseProgression.getStatus() == ExerciseProgression.Status.Active) {
            requireFreeSequence(request.getExerciseId(), request.getSequenceOrder(), id);
        }

        exerciseProgression.setExercise(exercise);
        exerciseProgression.setProgression(progression);
        exerciseProgression.setSequenceOrder(request.getSequenceOrder());
        exerciseProgression.setModifiedBy(adminId(adminEmail));

        // Flush so @PreUpdate has set MODIFIED_AT before the response is built
        return toDto(exerciseProgressionRepository.saveAndFlush(exerciseProgression));
    }

    /** Soft delete: marks the record Inactive. The row is never removed. */
    @Transactional
    public ExerciseProgressionDto deactivateExerciseProgression(Integer id, String adminEmail) {
        return setStatus(id, ExerciseProgression.Status.Inactive, adminEmail);
    }

    @Transactional
    public ExerciseProgressionDto activateExerciseProgression(Integer id, String adminEmail) {
        ExerciseProgression exerciseProgression = findExerciseProgression(id);
        requireFreeSequence(exerciseProgression.getExercise().getExerciseId(),
                exerciseProgression.getSequenceOrder(), id);
        return setStatus(id, ExerciseProgression.Status.Active, adminEmail);
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private ExerciseProgression findExerciseProgression(Integer id) {
        return exerciseProgressionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Exercise progression not found"));
    }

    private Exercise findExercise(Integer id) {
        return exerciseRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Exercise not found"));
    }

    private Progression findOrCreateProgression(String name, String adminEmail) {
        String trimmed = name.trim();
        return progressionRepository.findFirstByProgressionNameIgnoreCaseOrderByProgressionId(trimmed)
                .orElseGet(() -> progressionRepository.save(Progression.builder()
                        .progressionName(trimmed)
                        .createdBy(adminId(adminEmail))
                        .build()));
    }

    private static ResponseStatusException duplicate() {
        return new ResponseStatusException(HttpStatus.CONFLICT,
                "This exercise already has this progression");
    }

    private void requireFreeSequence(Integer exerciseId, Integer sequenceOrder, Integer ownId) {
        if (exerciseProgressionRepository
                .existsByExercise_ExerciseIdAndSequenceOrderAndStatusAndExerciseProgressionIdNot(
                        exerciseId, sequenceOrder, ExerciseProgression.Status.Active, ownId)) {
            throw sequenceTaken(sequenceOrder);
        }
    }

    private static ResponseStatusException sequenceTaken(Integer sequenceOrder) {
        return new ResponseStatusException(HttpStatus.CONFLICT,
                "This exercise already has a progression at sequence " + sequenceOrder);
    }

    private ExerciseProgressionDto setStatus(Integer id, ExerciseProgression.Status status, String adminEmail) {
        ExerciseProgression exerciseProgression = findExerciseProgression(id);
        exerciseProgression.setStatus(status);
        exerciseProgression.setModifiedBy(adminId(adminEmail));
        return toDto(exerciseProgressionRepository.saveAndFlush(exerciseProgression));
    }

    /** USER_ID of the logged-in admin, for CREATED_BY / MODIFIED_BY. */
    private Integer adminId(String adminEmail) {
        return userRepository.findByUserEmail(adminEmail)
                .map(User::getUserId)
                .orElse(null);
    }

    private static ExerciseProgressionDto toDto(ExerciseProgression item) {
        return ExerciseProgressionDto.builder()
                .exerciseProgressionId(item.getExerciseProgressionId())
                .exerciseId(item.getExercise().getExerciseId())
                .progressionId(item.getProgression().getProgressionId())
                .progressionName(item.getProgression().getProgressionName())
                .sequenceOrder(item.getSequenceOrder())
                .status(item.getStatus())
                .createdAt(item.getCreatedAt())
                .createdBy(item.getCreatedBy())
                .modifiedAt(item.getModifiedAt())
                .modifiedBy(item.getModifiedBy())
                .build();
    }
}
