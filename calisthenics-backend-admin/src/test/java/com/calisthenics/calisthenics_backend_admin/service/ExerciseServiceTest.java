package com.calisthenics.calisthenics_backend_admin.service;

import com.calisthenics.calisthenics_backend_common.dto.CreateExerciseDto;
import com.calisthenics.calisthenics_backend_common.dto.ExerciseDto;
import com.calisthenics.calisthenics_backend_common.dto.UpdateExerciseDto;
import com.calisthenics.calisthenics_backend_common.entity.Exercise;
import com.calisthenics.calisthenics_backend_common.entity.User;
import com.calisthenics.calisthenics_backend_common.repository.ExerciseRepository;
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
class ExerciseServiceTest {

    private static final String ADMIN_EMAIL = "admin@example.com";

    @Mock
    private ExerciseRepository exerciseRepository;
    @Mock
    private UserRepository userRepository;
    @InjectMocks
    private ExerciseService exerciseService;

    @Test
    void createExerciseSavesActiveExerciseCreatedByAdmin() {
        stubAdmin();
        when(exerciseRepository.existsByExerciseNameIgnoreCase("Push-ups")).thenReturn(false);
        when(exerciseRepository.save(any(Exercise.class))).thenAnswer(call -> call.getArgument(0));

        ExerciseDto result = exerciseService.createExercise(createRequest(), ADMIN_EMAIL);

        ArgumentCaptor<Exercise> saved = ArgumentCaptor.forClass(Exercise.class);
        verify(exerciseRepository).save(saved.capture());
        assertThat(saved.getValue().getStatus()).isEqualTo(Exercise.Status.Active);
        assertThat(saved.getValue().getExerciseName()).isEqualTo("Push-ups");
        assertThat(saved.getValue().getCreatedBy()).isEqualTo(1);
        assertThat(result.getExerciseDifficulty()).isEqualTo(Exercise.Difficulty.Beginner);
    }

    @Test
    void createExerciseRejectsDuplicateName() {
        when(exerciseRepository.existsByExerciseNameIgnoreCase("Push-ups")).thenReturn(true);

        assertStatus(() -> exerciseService.createExercise(createRequest(), ADMIN_EMAIL), HttpStatus.CONFLICT);
        verify(exerciseRepository, never()).save(any());
    }

    @Test
    void updateExerciseChangesFieldsButNotStatus() {
        Exercise existing = existingExercise();
        existing.setStatus(Exercise.Status.Inactive);
        stubAdmin();
        when(exerciseRepository.findById(5)).thenReturn(Optional.of(existing));
        when(exerciseRepository.existsByExerciseNameIgnoreCaseAndExerciseIdNot("Pull-ups", 5)).thenReturn(false);
        when(exerciseRepository.saveAndFlush(existing)).thenReturn(existing);

        exerciseService.updateExercise(5, updateRequest(), ADMIN_EMAIL);

        assertThat(existing.getExerciseName()).isEqualTo("Pull-ups");
        assertThat(existing.getExerciseDifficulty()).isEqualTo(Exercise.Difficulty.Intermediate);
        assertThat(existing.getModifiedBy()).isEqualTo(1);
        assertThat(existing.getStatus()).isEqualTo(Exercise.Status.Inactive);
    }

    @Test
    void updateExerciseRejectsNameUsedByAnotherExercise() {
        when(exerciseRepository.findById(5)).thenReturn(Optional.of(existingExercise()));
        when(exerciseRepository.existsByExerciseNameIgnoreCaseAndExerciseIdNot("Pull-ups", 5)).thenReturn(true);

        assertStatus(() -> exerciseService.updateExercise(5, updateRequest(), ADMIN_EMAIL), HttpStatus.CONFLICT);
        verify(exerciseRepository, never()).saveAndFlush(any());
    }

    @Test
    void updateExerciseThrowsNotFound() {
        when(exerciseRepository.findById(99)).thenReturn(Optional.empty());

        assertStatus(() -> exerciseService.updateExercise(99, updateRequest(), ADMIN_EMAIL), HttpStatus.NOT_FOUND);
        verify(exerciseRepository, never()).saveAndFlush(any());
    }

    @Test
    void deactivateExerciseSetsInactiveWithoutDeleting() {
        Exercise existing = existingExercise();
        stubAdmin();
        when(exerciseRepository.findById(5)).thenReturn(Optional.of(existing));
        when(exerciseRepository.saveAndFlush(existing)).thenReturn(existing);

        ExerciseDto result = exerciseService.deactivateExercise(5, ADMIN_EMAIL);

        assertThat(result.getStatus()).isEqualTo(Exercise.Status.Inactive);
        assertThat(existing.getModifiedBy()).isEqualTo(1);
        verify(exerciseRepository, never()).delete(any());
        verify(exerciseRepository, never()).deleteById(any());
    }

    @Test
    void activateExerciseSetsActive() {
        Exercise existing = existingExercise();
        existing.setStatus(Exercise.Status.Inactive);
        stubAdmin();
        when(exerciseRepository.findById(5)).thenReturn(Optional.of(existing));
        when(exerciseRepository.saveAndFlush(existing)).thenReturn(existing);

        assertThat(exerciseService.activateExercise(5, ADMIN_EMAIL).getStatus())
                .isEqualTo(Exercise.Status.Active);
    }

    @Test
    void deactivateExerciseThrowsNotFound() {
        when(exerciseRepository.findById(99)).thenReturn(Optional.empty());

        assertStatus(() -> exerciseService.deactivateExercise(99, ADMIN_EMAIL), HttpStatus.NOT_FOUND);
    }

    private void stubAdmin() {
        when(userRepository.findByUserEmail(ADMIN_EMAIL))
                .thenReturn(Optional.of(User.builder().userId(1).build()));
    }

    private static void assertStatus(Runnable action, HttpStatus expected) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        exception -> assertThat(exception.getStatusCode()).isEqualTo(expected));
    }

    private static CreateExerciseDto createRequest() {
        return CreateExerciseDto.builder()
                .exerciseName(" Push-ups ")
                .exerciseDescription("Chest and triceps")
                .exerciseDifficulty(Exercise.Difficulty.Beginner)
                .build();
    }

    private static UpdateExerciseDto updateRequest() {
        return UpdateExerciseDto.builder()
                .exerciseName("Pull-ups")
                .exerciseDifficulty(Exercise.Difficulty.Intermediate)
                .build();
    }

    private static Exercise existingExercise() {
        return Exercise.builder()
                .exerciseId(5).exerciseName("Push-ups")
                .exerciseDifficulty(Exercise.Difficulty.Beginner)
                .build();
    }
}
