package com.calisthenics.calisthenics_backend_admin.controller;

import com.calisthenics.calisthenics_backend_admin.service.ClassService;
import com.calisthenics.calisthenics_backend_common.dto.ClassDto;
import com.calisthenics.calisthenics_backend_common.dto.CreateClassDto;
import com.calisthenics.calisthenics_backend_common.dto.UpdateClassDto;
import com.calisthenics.calisthenics_backend_common.entity.CalisthenicsClass;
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
 * Class configuration endpoints for the admin panel. All require a valid admin-panel JWT.
 * Errors are returned as { "error": "..." }.
 */
@RestController
@RequestMapping("/api/classes")
@RequiredArgsConstructor
public class ClassController {

    private final ClassService classService;

    /**
     * POST /api/classes
     * Body: { "name", "description", "date" (yyyy-MM-dd), "startTime" (HH:mm), "endTime" (HH:mm),
     *         "location", "price" }
     */
    @PostMapping
    public ResponseEntity<ClassDto> createClass(
            @Valid @RequestBody CreateClassDto request,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(classService.createClass(request, authentication.getName()));
    }

    /**
     * GET /api/classes?status=Active|Inactive|Cancelled
     * Returns every class when status is omitted.
     */
    @GetMapping
    public List<ClassDto> getClasses(@RequestParam(required = false) CalisthenicsClass.Status status) {
        return classService.getClasses(status);
    }

    /** GET /api/classes/{id} */
    @GetMapping("/{id}")
    public ClassDto getClass(@PathVariable Integer id) {
        return classService.getClass(id);
    }

    /**
     * PUT /api/classes/{id}
     * Body: as for POST.
     */
    @PutMapping("/{id}")
    public ClassDto updateClass(
            @PathVariable Integer id,
            @Valid @RequestBody UpdateClassDto request,
            Authentication authentication) {
        return classService.updateClass(id, request, authentication.getName());
    }

    /** DELETE /api/classes/{id} - hides the class (status Inactive); nothing is deleted. */
    @DeleteMapping("/{id}")
    public ClassDto hideClass(@PathVariable Integer id, Authentication authentication) {
        return classService.hideClass(id, authentication.getName());
    }

    /** PUT /api/classes/{id}/activate - makes a hidden class Active again. */
    @PutMapping("/{id}/activate")
    public ClassDto activateClass(@PathVariable Integer id, Authentication authentication) {
        return classService.activateClass(id, authentication.getName());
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
