package com.calisthenics.calisthenics_backend_admin.controller;

import com.calisthenics.calisthenics_backend_admin.service.ExerciseService;
import com.calisthenics.calisthenics_backend_common.dto.CreateExerciseDto;
import com.calisthenics.calisthenics_backend_common.dto.ExerciseDto;
import com.calisthenics.calisthenics_backend_common.dto.UpdateExerciseDto;
import com.calisthenics.calisthenics_backend_common.entity.Exercise;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Exercise configuration endpoints for the admin panel. All require a valid admin-panel JWT.
 * Errors are returned as { "error": "..." }.
 */
@RestController
@RequestMapping("/api/exercises")
@RequiredArgsConstructor
public class ExerciseController {

    private final ExerciseService exerciseService;

    /**
     * POST /api/exercises
     * Body: { "exerciseName", "exerciseDescription", "exerciseDifficulty"
     *         (Beginner|Intermediate|Advanced|Expert), "exerciseImage" (base64, optional) }
     */
    @PostMapping
    public ResponseEntity<ExerciseDto> createExercise(
            @Valid @RequestBody CreateExerciseDto request,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(exerciseService.createExercise(request, authentication.getName()));
    }

    /**
     * GET /api/exercises?status=Active|Inactive
     * Returns every exercise when status is omitted.
     */
    @GetMapping
    public List<ExerciseDto> getExercises(@RequestParam(required = false) Exercise.Status status) {
        return exerciseService.getExercises(status);
    }

    /** GET /api/exercises/{id} */
    @GetMapping("/{id}")
    public ExerciseDto getExercise(@PathVariable Integer id) {
        return exerciseService.getExercise(id);
    }

    /**
     * PUT /api/exercises/{id}
     * Body: as for POST. Status is not changed here.
     */
    @PutMapping("/{id}")
    public ExerciseDto updateExercise(
            @PathVariable Integer id,
            @Valid @RequestBody UpdateExerciseDto request,
            Authentication authentication) {
        return exerciseService.updateExercise(id, request, authentication.getName());
    }

    /** DELETE /api/exercises/{id} - deactivates the exercise (status Inactive); nothing is deleted. */
    @DeleteMapping("/{id}")
    public ExerciseDto deactivateExercise(@PathVariable Integer id, Authentication authentication) {
        return exerciseService.deactivateExercise(id, authentication.getName());
    }

    /** PUT /api/exercises/{id}/activate - makes a deactivated exercise Active again. */
    @PutMapping("/{id}/activate")
    public ExerciseDto activateExercise(@PathVariable Integer id, Authentication authentication) {
        return exerciseService.activateExercise(id, authentication.getName());
    }

    // ------------------------------------------------------------------
    // Error handling
    // ------------------------------------------------------------------

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> handleStatus(ResponseStatusException exception) {
        return ResponseEntity.status(exception.getStatusCode())
                .body(Map.of("error", String.valueOf(exception.getReason())));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidation(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getDefaultMessage())
                .sorted()
                .collect(Collectors.joining(", "));
        return ResponseEntity.badRequest().body(Map.of("error", message));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, String>> handleTypeMismatch(MethodArgumentTypeMismatchException exception) {
        return ResponseEntity.badRequest().body(Map.of("error", "Invalid value for " + exception.getName()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> handleUnreadable(HttpMessageNotReadableException exception) {
        return ResponseEntity.badRequest().body(Map.of("error", "Invalid request body"));
    }
}
