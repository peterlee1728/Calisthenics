package com.calisthenics.calisthenics_backend_admin.controller;

import com.calisthenics.calisthenics_backend_admin.service.ExerciseProgressionService;
import com.calisthenics.calisthenics_backend_common.dto.CreateExerciseProgressionDto;
import com.calisthenics.calisthenics_backend_common.dto.ExerciseProgressionDto;
import com.calisthenics.calisthenics_backend_common.dto.UpdateExerciseProgressionDto;
import com.calisthenics.calisthenics_backend_common.entity.ExerciseProgression;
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
 * Exercise progression configuration endpoints for the admin panel. All require a valid admin-panel JWT.
 * Errors are returned as { "error": "..." }.
 */
@RestController
@RequestMapping("/api/exercise-progressions")
@RequiredArgsConstructor
public class ExerciseProgressionController {

    private final ExerciseProgressionService exerciseProgressionService;

    /**
     * POST /api/exercise-progressions
     * Body: { "exerciseId", "progressionId", "sequenceOrder" (>= 1) }. Created as Active.
     */
    @PostMapping
    public ResponseEntity<ExerciseProgressionDto> createExerciseProgression(
            @Valid @RequestBody CreateExerciseProgressionDto request,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(exerciseProgressionService.createExerciseProgression(request, authentication.getName()));
    }

    /**
     * GET /api/exercise-progressions?status=Active|Inactive
     * Returns every record when status is omitted.
     */
    @GetMapping
    public List<ExerciseProgressionDto> getExerciseProgressions(@RequestParam(required = false) ExerciseProgression.Status status) {
        return exerciseProgressionService.getExerciseProgressions(status);
    }

    /** GET /api/exercise-progressions/{id} */
    @GetMapping("/{id}")
    public ExerciseProgressionDto getExerciseProgression(@PathVariable Integer id) {
        return exerciseProgressionService.getExerciseProgression(id);
    }

    /**
     * PUT /api/exercise-progressions/{id}
     * Body: as for POST (extra fields such as status are ignored). Status is not changed here.
     */
    @PutMapping("/{id}")
    public ExerciseProgressionDto updateExerciseProgression(
            @PathVariable Integer id,
            @Valid @RequestBody UpdateExerciseProgressionDto request,
            Authentication authentication) {
        return exerciseProgressionService.updateExerciseProgression(id, request, authentication.getName());
    }

    /** DELETE /api/exercise-progressions/{id} - deactivates the record (status Inactive); nothing is deleted. */
    @DeleteMapping("/{id}")
    public ExerciseProgressionDto deactivateExerciseProgression(@PathVariable Integer id, Authentication authentication) {
        return exerciseProgressionService.deactivateExerciseProgression(id, authentication.getName());
    }

    /** PUT /api/exercise-progressions/{id}/activate - makes a deactivated record Active again. */
    @PutMapping("/{id}/activate")
    public ExerciseProgressionDto activateExerciseProgression(@PathVariable Integer id, Authentication authentication) {
        return exerciseProgressionService.activateExerciseProgression(id, authentication.getName());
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
