package com.calisthenics.calisthenics_backend_admin.controller;

import com.calisthenics.calisthenics_backend_common.dto.LoginRequestDto;
import com.calisthenics.calisthenics_backend_common.dto.LoginResponseDto;
import com.calisthenics.calisthenics_backend_common.dto.ChangePasswordRequestDto;
import com.calisthenics.calisthenics_backend_common.dto.ForgotPasswordRequestDto;
import com.calisthenics.calisthenics_backend_common.dto.ResetPasswordRequestDto;
import com.calisthenics.calisthenics_backend_common.dto.VerifyResetCodeRequestDto;
//import com.calisthenics.calisthenics_backend_common.dto.RegisterRequestDto;
//import com.calisthenics.calisthenics_backend_common.dto.RegisterResponseDto;
import com.calisthenics.calisthenics_backend_admin.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * POST /api/auth/login
     * Body: { "email": "admin@example.com", "password": "plain" }
     * Returns: { "token": "eyJ...", "role": "Admin", "fullName": "John Doe", "email": "..." }
     */
    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequestDto request) {
        try {
            LoginResponseDto response = authService.login(request);
            return ResponseEntity.ok(response);
        } catch (AuthenticationException exception) {
            return ResponseEntity.status(401)
                    .body(java.util.Map.of("error", "Invalid email or password"));
        }
    }

    @PostMapping("/change-password")
    public ResponseEntity<?> changePassword(
            @Valid @RequestBody ChangePasswordRequestDto request,
            Authentication authentication) { // CHANGE 1: Spring supplies the logged-in user from the JWT
        try {
            // CHANGE 2: pass the email too. The service is void, so there is no result to store
            authService.changePassword(authentication.getName(), request);
            return ResponseEntity.ok(java.util.Map.of("message", "Password changed successfully"));
        } catch (IllegalArgumentException exception) { // CHANGE 3: catch what the service throws
            // CHANGE 4: 400 instead of 401, with the service's own message
            return ResponseEntity.badRequest()
                    .body(java.util.Map.of("error", exception.getMessage()));
        }
    }

    /**
     * POST /api/auth/forgot-password   (public)
     * Body: { "email": "admin@example.com" }
     * Always returns 200 with the same message, whether or not the email exists.
     */
    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgotPassword(@Valid @RequestBody ForgotPasswordRequestDto request) {
        authService.requestPasswordReset(request.getEmail());
        return ResponseEntity.ok(java.util.Map.of("message",
                "If that email belongs to an account, a 6-digit code has been sent to it."));
    }

    /**
     * POST /api/auth/verify-reset-code   (public)
     * Body: { "email": "...", "code": "123456" }
     * Checks the code without using it up, so the UI can move to the new-password step.
     */
    @PostMapping("/verify-reset-code")
    public ResponseEntity<?> verifyResetCode(@Valid @RequestBody VerifyResetCodeRequestDto request) {
        try {
            authService.verifyResetCode(request.getEmail(), request.getCode());
            return ResponseEntity.ok(java.util.Map.of("message", "Code verified"));
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest()
                    .body(java.util.Map.of("error", exception.getMessage()));
        }
    }

    /**
     * POST /api/auth/reset-password   (public)
     * Body: { "email": "...", "code": "123456", "newPassword": "...", "confirmPassword": "..." }
     */
    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(@Valid @RequestBody ResetPasswordRequestDto request) {
        try {
            authService.resetPassword(request);
            return ResponseEntity.ok(java.util.Map.of("message", "Password reset successfully"));
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest()
                    .body(java.util.Map.of("error", exception.getMessage()));
        }
    }

    // @PostMapping("/register")
    // public ResponseEntity<?> register(@Valid @RequestBody RegisterRequestDto request) {
    //     try {
    //         RegisterResponseDto response = authService.register(request);
    //         return ResponseEntity.ok(response);
    //     } catch (AuthenticationException exception) {
    //         return ResponseEntity.status(401)
    //                 .body(java.util.Map.of("error", "Invalid email or password"));
    //     }
    // }

    // @PostMapping("/logout")
    // public ResponseEntity<?> logout() {
    //     try {
    //         authService.logout();
    //         return ResponseEntity.ok(java.util.Map.of("message", "Logged out successfully"));
    //     } catch (AuthenticationException exception) {
    //         return ResponseEntity.status(401)
    //                 .body(java.util.Map.of("error", "Invalid email or password"));
    //     }
    // }
}
