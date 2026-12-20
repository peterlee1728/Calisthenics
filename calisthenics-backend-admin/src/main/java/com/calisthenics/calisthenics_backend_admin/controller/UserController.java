package com.calisthenics.calisthenics_backend_admin.controller;

import com.calisthenics.calisthenics_backend_admin.service.UserService;
import com.calisthenics.calisthenics_backend_common.dto.CreateUserDto;
import com.calisthenics.calisthenics_backend_common.dto.UpdateUserDto;
import com.calisthenics.calisthenics_backend_common.dto.UserDto;
import com.calisthenics.calisthenics_backend_common.entity.User;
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
 * User configuration endpoints for the admin panel. All require a valid admin-panel JWT.
 * Errors are returned as { "error": "..." }.
 */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    /**
     * POST /api/users
     * Body: { "firstName", "lastName", "gender", "age", "email", "mobile", "emergencyName",
     *         "emergencyPhone", "weight", "height" (cm), "role", "password" }
     */
    @PostMapping
    public ResponseEntity<UserDto> createUser(
            @Valid @RequestBody CreateUserDto request,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(userService.createUser(request, authentication.getName()));
    }

    /**
     * GET /api/users?status=Active|Inactive|Suspended
     * Returns every user when status is omitted.
     */
    @GetMapping
    public List<UserDto> getUsers(@RequestParam(required = false) User.Status status) {
        return userService.getUsers(status);
    }

    /** GET /api/users/{id} */
    @GetMapping("/{id}")
    public UserDto getUser(@PathVariable Integer id) {
        return userService.getUser(id);
    }

    /**
     * PUT /api/users/{id}
     * Body: as for POST, without "password".
     */
    @PutMapping("/{id}")
    public UserDto updateUser(
            @PathVariable Integer id,
            @Valid @RequestBody UpdateUserDto request,
            Authentication authentication) {
        return userService.updateUser(id, request, authentication.getName());
    }

    /** DELETE /api/users/{id} - hides the user (status Inactive); nothing is deleted. */
    @DeleteMapping("/{id}")
    public UserDto hideUser(@PathVariable Integer id, Authentication authentication) {
        return userService.hideUser(id, authentication.getName());
    }

    /** PUT /api/users/{id}/activate - makes a hidden user Active again. */
    @PutMapping("/{id}/activate")
    public UserDto activateUser(@PathVariable Integer id, Authentication authentication) {
        return userService.activateUser(id, authentication.getName());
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
