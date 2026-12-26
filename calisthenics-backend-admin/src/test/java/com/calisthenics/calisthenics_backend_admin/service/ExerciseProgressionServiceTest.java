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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExerciseProgressionServiceTest {

    private static final String ADMIN_EMAIL = "admin@example.com";

    @Mock
    private ExerciseProgressionRepository exerciseProgressionRepository;
    @Mock
    private ExerciseRepository exerciseRepository;
    @Mock
    private ProgressionRepository progressionRepository;
    @Mock
    private UserRepository userRepository;
    @InjectMocks
    private ExerciseProgressionService service;

    @Test
    void createSavesActiveRecordCreatedByAdmin() {
        stubAdmin();
        stubExerciseAndProgression();
        when(exerciseProgressionRepository.existsByExercise_ExerciseIdAndProgression_ProgressionId(2, 3))
                .thenReturn(false);
        when(exerciseProgressionRepository.save(any(ExerciseProgression.class)))
                .thenAnswer(call -> call.getArgument(0));

        ExerciseProgressionDto result = service.createExerciseProgression(createRequest(), ADMIN_EMAIL);

        ArgumentCaptor<ExerciseProgression> saved = ArgumentCaptor.forClass(ExerciseProgression.class);
        verify(exerciseProgressionRepository).save(saved.capture());
        assertThat(saved.getValue().getStatus()).isEqualTo(ExerciseProgression.Status.Active);
        assertThat(saved.getValue().getSequenceOrder()).isEqualTo(1);
        assertThat(saved.getValue().getCreatedBy()).isEqualTo(1);
        assertThat(result.getExerciseId()).isEqualTo(2);
        assertThat(result.getProgressionId()).isEqualTo(3);
    }

    @Test
    void createAddsAProgressionThatDoesNotExistYet() {
        stubAdmin();
        when(exerciseRepository.findById(2)).thenReturn(Optional.of(exercise(2)));
        when(progressionRepository.findFirstByProgressionNameIgnoreCaseOrderByProgressionId("Dead hang"))
                .thenReturn(Optional.empty());
        when(progressionRepository.save(any(Progression.class))).thenAnswer(call -> {
            Progression progression = call.getArgument(0);
            progression.setProgressionId(8);
            return progression;
        });
        when(exerciseProgressionRepository.save(any(ExerciseProgression.class)))
                .thenAnswer(call -> call.getArgument(0));
        CreateExerciseProgressionDto request = createRequest();
        request.setProgressionName("  Dead hang ");

        ExerciseProgressionDto result = service.createExerciseProgression(request, ADMIN_EMAIL);

        assertThat(result.getProgressionId()).isEqualTo(8);
        assertThat(result.getProgressionName()).isEqualTo("Dead hang");
    }

    @Test
    void createRejectsDuplicateExerciseAndProgression() {
        stubExerciseAndProgression();
        when(exerciseProgressionRepository.existsByExercise_ExerciseIdAndProgression_ProgressionId(2, 3))
                .thenReturn(true);

        assertStatus(() -> service.createExerciseProgression(createRequest(), ADMIN_EMAIL), HttpStatus.CONFLICT);
        verify(exerciseProgressionRepository, never()).save(any());
    }

    @Test
    void createRejectsTakenSequenceOrder() {
        stubExerciseAndProgression();
        when(exerciseProgressionRepository.existsByExercise_ExerciseIdAndSequenceOrderAndStatus(
                2, 1, ExerciseProgression.Status.Active)).thenReturn(true);

        assertStatus(() -> service.createExerciseProgression(createRequest(), ADMIN_EMAIL), HttpStatus.CONFLICT);
        verify(exerciseProgressionRepository, never()).save(any());
    }

    @Test
    void updateRejectsSequenceOrderUsedByAnotherRecord() {
        stubExerciseAndProgression();
        when(exerciseProgressionRepository.findById(5)).thenReturn(Optional.of(existingItem()));
        stubSequenceTaken(2, 4);

        assertStatus(() -> service.updateExerciseProgression(5, updateRequest(), ADMIN_EMAIL), HttpStatus.CONFLICT);
        verify(exerciseProgressionRepository, never()).saveAndFlush(any());
    }

    @Test
    void activateRejectsSequenceOrderTakenSinceDeactivation() {
        ExerciseProgression existing = existingItem();
        existing.setStatus(ExerciseProgression.Status.Inactive);
        when(exerciseProgressionRepository.findById(5)).thenReturn(Optional.of(existing));
        stubSequenceTaken(1, 1);

        assertStatus(() -> service.activateExerciseProgression(5, ADMIN_EMAIL), HttpStatus.CONFLICT);
        assertThat(existing.getStatus()).isEqualTo(ExerciseProgression.Status.Inactive);
    }

    @Test
    void createThrowsNotFoundForUnknownExercise() {
        when(exerciseRepository.findById(2)).thenReturn(Optional.empty());

        assertStatus(() -> service.createExerciseProgression(createRequest(), ADMIN_EMAIL), HttpStatus.NOT_FOUND);
        verify(exerciseProgressionRepository, never()).save(any());
    }

    @Test
    void updateChangesFieldsButNotStatus() {
        ExerciseProgression existing = existingItem();
        existing.setStatus(ExerciseProgression.Status.Inactive);
        stubAdmin();
        stubExerciseAndProgression();
        when(exerciseProgressionRepository.findById(5)).thenReturn(Optional.of(existing));
        when(exerciseProgressionRepository
                .existsByExercise_ExerciseIdAndProgression_ProgressionIdAndExerciseProgressionIdNot(2, 3, 5))
                .thenReturn(false);
        when(exerciseProgressionRepository.saveAndFlush(existing)).thenReturn(existing);

        service.updateExerciseProgression(5, updateRequest(), ADMIN_EMAIL);

        assertThat(existing.getSequenceOrder()).isEqualTo(4);
        assertThat(existing.getExercise().getExerciseId()).isEqualTo(2);
        assertThat(existing.getProgression().getProgressionId()).isEqualTo(3);
        assertThat(existing.getModifiedBy()).isEqualTo(1);
        assertThat(existing.getStatus()).isEqualTo(ExerciseProgression.Status.Inactive);
    }

    @Test
    void updateRejectsPairUsedByAnotherRecord() {
        stubExerciseAndProgression();
        when(exerciseProgressionRepository.findById(5)).thenReturn(Optional.of(existingItem()));
        when(exerciseProgressionRepository
                .existsByExercise_ExerciseIdAndProgression_ProgressionIdAndExerciseProgressionIdNot(2, 3, 5))
                .thenReturn(true);

        assertStatus(() -> service.updateExerciseProgression(5, updateRequest(), ADMIN_EMAIL), HttpStatus.CONFLICT);
        verify(exerciseProgressionRepository, never()).saveAndFlush(any());
    }

    @Test
    void updateThrowsNotFound() {
        when(exerciseProgressionRepository.findById(99)).thenReturn(Optional.empty());

        assertStatus(() -> service.updateExerciseProgression(99, updateRequest(), ADMIN_EMAIL), HttpStatus.NOT_FOUND);
        verify(exerciseProgressionRepository, never()).saveAndFlush(any());
    }

    @Test
    void deactivateSetsInactiveWithoutDeleting() {
        ExerciseProgression existing = existingItem();
        stubAdmin();
        when(exerciseProgressionRepository.findById(5)).thenReturn(Optional.of(existing));
        when(exerciseProgressionRepository.saveAndFlush(existing)).thenReturn(existing);

        ExerciseProgressionDto result = service.deactivateExerciseProgression(5, ADMIN_EMAIL);

        assertThat(result.getStatus()).isEqualTo(ExerciseProgression.Status.Inactive);
        assertThat(existing.getModifiedBy()).isEqualTo(1);
        verify(exerciseProgressionRepository, never()).delete(any());
        verify(exerciseProgressionRepository, never()).deleteById(any());
    }

    @Test
    void activateSetsActive() {
        ExerciseProgression existing = existingItem();
        existing.setStatus(ExerciseProgression.Status.Inactive);
        stubAdmin();
        when(exerciseProgressionRepository.findById(5)).thenReturn(Optional.of(existing));
        when(exerciseProgressionRepository.saveAndFlush(existing)).thenReturn(existing);

        assertThat(service.activateExerciseProgression(5, ADMIN_EMAIL).getStatus())
                .isEqualTo(ExerciseProgression.Status.Active);
    }

    @Test
    void deactivateThrowsNotFound() {
        when(exerciseProgressionRepository.findById(99)).thenReturn(Optional.empty());

        assertStatus(() -> service.deactivateExerciseProgression(99, ADMIN_EMAIL), HttpStatus.NOT_FOUND);
    }

    private void stubAdmin() {
        when(userRepository.findByUserEmail(ADMIN_EMAIL))
                .thenReturn(Optional.of(User.builder().userId(1).build()));
    }

    private void stubSequenceTaken(int exerciseId, int sequenceOrder) {
        when(exerciseProgressionRepository
                .existsByExercise_ExerciseIdAndSequenceOrderAndStatusAndExerciseProgressionIdNot(
                        exerciseId, sequenceOrder, ExerciseProgression.Status.Active, 5))
                .thenReturn(true);
    }

    private void stubExerciseAndProgression() {
        when(exerciseRepository.findById(2)).thenReturn(Optional.of(exercise(2)));
        when(progressionRepository.findFirstByProgressionNameIgnoreCaseOrderByProgressionId("Knee push-ups"))
                .thenReturn(Optional.of(progression(3)));
    }

    private static void assertStatus(Runnable action, HttpStatus expected) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        exception -> assertThat(exception.getStatusCode()).isEqualTo(expected));
    }

    private static Exercise exercise(int id) {
        return Exercise.builder().exerciseId(id).exerciseName("Push-ups").build();
    }

    private static Progression progression(int id) {
        return Progression.builder().progressionId(id).progressionName("Knee push-ups").build();
    }

    private static CreateExerciseProgressionDto createRequest() {
        return CreateExerciseProgressionDto.builder().exerciseId(2).progressionName("Knee push-ups").sequenceOrder(1).build();
    }

    private static UpdateExerciseProgressionDto updateRequest() {
        return UpdateExerciseProgressionDto.builder().exerciseId(2).progressionName("Knee push-ups").sequenceOrder(4).build();
    }

    private static ExerciseProgression existingItem() {
        return ExerciseProgression.builder()
                .exerciseProgressionId(5).exercise(exercise(1)).progression(progression(1)).sequenceOrder(1)
                .build();
    }
}
