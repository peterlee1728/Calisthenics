package com.calisthenics.calisthenics_backend_admin.controller;

import com.calisthenics.calisthenics_backend_admin.service.ProgressionService;
import com.calisthenics.calisthenics_backend_common.dto.ProgressionDto;
import com.calisthenics.calisthenics_backend_common.entity.Progression;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

/**
 * Read-only progression endpoints (names for the exercise-progression list). Requires an admin-panel JWT.
 * Errors are returned as { "error": "..." }.
 */
@RestController
@RequestMapping("/api/progressions")
@RequiredArgsConstructor
public class ProgressionController {

    private final ProgressionService progressionService;

    /** GET /api/progressions?status=Active|Inactive - every progression when status is omitted. */
    @GetMapping
    public List<ProgressionDto> getProgressions(@RequestParam(required = false) Progression.Status status) {
        return progressionService.getProgressions(status);
    }

    /** GET /api/progressions/{id} */
    @GetMapping("/{id}")
    public ProgressionDto getProgression(@PathVariable Integer id) {
        return progressionService.getProgression(id);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> handleStatus(ResponseStatusException exception) {
        return ResponseEntity.status(exception.getStatusCode())
                .body(Map.of("error", String.valueOf(exception.getReason())));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, String>> handleTypeMismatch(MethodArgumentTypeMismatchException exception) {
        return ResponseEntity.badRequest().body(Map.of("error", "Invalid value for " + exception.getName()));
    }
}
