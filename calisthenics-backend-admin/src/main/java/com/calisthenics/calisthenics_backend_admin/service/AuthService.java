package com.calisthenics.calisthenics_backend_admin.service;

import com.calisthenics.calisthenics_backend_common.dto.LoginRequestDto;
import com.calisthenics.calisthenics_backend_common.dto.LoginResponseDto;
import com.calisthenics.calisthenics_backend_common.entity.PasswordResetCode;
import com.calisthenics.calisthenics_backend_common.entity.User;
import com.calisthenics.calisthenics_backend_common.repository.PasswordResetCodeRepository;
import com.calisthenics.calisthenics_backend_common.repository.UserRepository;
import com.calisthenics.calisthenics_backend_admin.security.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.MailException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.calisthenics.calisthenics_backend_common.dto.ChangePasswordRequestDto;
import com.calisthenics.calisthenics_backend_common.dto.ResetPasswordRequestDto;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    /** How long a reset code stays valid. */
    private static final int RESET_CODE_EXPIRY_MINUTES = 10;
    /** Wrong guesses allowed before the code is cancelled. */
    private static final int RESET_CODE_MAX_ATTEMPTS = 5;
    /** Minimum gap between two reset emails for the same user. */
    private static final int RESET_CODE_RESEND_SECONDS = 60;

    private static final String INVALID_CODE_MESSAGE = "Invalid or expired code";

    private final SecureRandom secureRandom = new SecureRandom();

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final PasswordResetCodeRepository passwordResetCodeRepository;
    private final UserDetailsService userDetailsService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final EmailService emailService;

    /**
     * Authenticates the admin user and returns a JWT token.
     * Throws AuthenticationException (→ 401) if credentials are invalid or role is Member.
     */
    public LoginResponseDto login(LoginRequestDto request) {
            // 1. Authenticate — throws BadCredentialsException / UsernameNotFoundException on failure
            authenticationManager.authenticate(
                            new UsernamePasswordAuthenticationToken(
                                            request.getEmail(),
                                            request.getPassword()));

            // 2. Load user and update last login timestamp
            User user = userRepository.findByUserEmail(request.getEmail())
                            .orElseThrow();

            user.setUserLastLogin(LocalDateTime.now());
            userRepository.save(user);

            // 3. Build JWT with role claim
            UserDetails userDetails = userDetailsService.loadUserByUsername(request.getEmail());
            String token = jwtService.generateToken(
                            userDetails,
                            Map.of("role", user.getUserRole().name()));

            // 4. Return response
            return LoginResponseDto.builder()
                            .token(token)
                            .role(user.getUserRole().name())
                            .fullName(user.getUserFn() + " " + user.getUserLn())
                            .email(user.getUserEmail())
                            .build();
    }

    public void changePassword(String email, ChangePasswordRequestDto request) {
        User user = userRepository.findByUserEmail(email)
                .orElseThrow();
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getUserPasswordHash())) {
                throw new IllegalArgumentException("Current password is incorrect");
        }
        if (request.getNewPassword().equals(request.getCurrentPassword())) {
                throw new IllegalArgumentException("New password must be different from the current password");
        }
        user.setUserPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
    }

    // ------------------------------------------------------------------
    // Forgot / reset password with a 6-digit email code
    // ------------------------------------------------------------------

    /**
     * Step 1: send a 6-digit code to the email if it belongs to an active admin-panel user.
     * Always returns normally, so callers can't use it to find out which emails exist.
     */
    @Transactional
    public void requestPasswordReset(String email) {
        Optional<User> found = userRepository.findByUserEmail(email.trim());
        if (found.isEmpty()) {
            log.debug("Password reset requested for unknown email");
            return;
        }
        User user = found.get();
        if (user.getUserRole() == User.Role.Member || user.getStatus() != User.Status.Active) {
            log.debug("Password reset requested for a user who cannot use the admin panel");
            return;
        }

        // Don't send emails too often for the same user
        Optional<PasswordResetCode> latest =
                passwordResetCodeRepository.findFirstByUserAndUsedFalseOrderByCreatedAtDesc(user);
        if (latest.isPresent() && latest.get().getCreatedAt() != null
                && latest.get().getCreatedAt().isAfter(LocalDateTime.now().minusSeconds(RESET_CODE_RESEND_SECONDS))) {
            log.debug("Password reset code requested again too soon; skipping");
            return;
        }

        // Cancel any older codes so only the newest one works
        List<PasswordResetCode> oldCodes = passwordResetCodeRepository.findByUserAndUsedFalse(user);
        oldCodes.forEach(c -> c.setUsed(true));
        passwordResetCodeRepository.saveAll(oldCodes);

        String code = String.format("%06d", secureRandom.nextInt(1_000_000));

        passwordResetCodeRepository.save(PasswordResetCode.builder()
                .user(user)
                .codeHash(passwordEncoder.encode(code))
                .expiresAt(LocalDateTime.now().plusMinutes(RESET_CODE_EXPIRY_MINUTES))
                .createdAt(LocalDateTime.now())
                .build());

        String body = "Hi " + user.getUserFn() + ",\n\n"
                + "Your Lever Lab password reset code is: " + code + "\n\n"
                + "This code expires in " + RESET_CODE_EXPIRY_MINUTES + " minutes. "
                + "If you didn't ask to reset your password, you can ignore this email.\n";
        try {
            emailService.sendEmail(user.getUserEmail(), "Your password reset code", body);
        } catch (MailException exception) {
            // Logged, not rethrown: the response stays the same whether or not the email exists
            log.error("Failed to send password reset email", exception);
        }
    }

    /**
     * Step 2 (optional for the UI): check the code before showing the new-password form.
     * Does not use up the code. Throws IllegalArgumentException if the code is wrong or expired.
     */
    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public void verifyResetCode(String email, String code) {
        User user = userRepository.findByUserEmail(email.trim())
                .orElseThrow(() -> new IllegalArgumentException(INVALID_CODE_MESSAGE));
        checkResetCode(user, code);
    }

    /**
     * Step 3: check the code again and set the new password. The code can't be used again.
     */
    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public void resetPassword(ResetPasswordRequestDto request) {
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new IllegalArgumentException("Passwords do not match");
        }
        User user = userRepository.findByUserEmail(request.getEmail().trim())
                .orElseThrow(() -> new IllegalArgumentException(INVALID_CODE_MESSAGE));

        PasswordResetCode resetCode = checkResetCode(user, request.getCode());

        user.setUserPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        resetCode.setUsed(true);
        passwordResetCodeRepository.save(resetCode);
    }

    /**
     * Returns the user's current code if it matches. Counts wrong guesses and
     * cancels the code after too many.
     */
    private PasswordResetCode checkResetCode(User user, String code) {
        PasswordResetCode resetCode = passwordResetCodeRepository
                .findFirstByUserAndUsedFalseOrderByCreatedAtDesc(user)
                .orElseThrow(() -> new IllegalArgumentException(INVALID_CODE_MESSAGE));

        if (resetCode.getExpiresAt().isBefore(LocalDateTime.now())) {
            resetCode.setUsed(true);
            passwordResetCodeRepository.save(resetCode);
            throw new IllegalArgumentException(INVALID_CODE_MESSAGE);
        }

        if (code == null || !passwordEncoder.matches(code, resetCode.getCodeHash())) {
            int attempts = resetCode.getAttempts() + 1;
            resetCode.setAttempts(attempts);
            if (attempts >= RESET_CODE_MAX_ATTEMPTS) {
                resetCode.setUsed(true);
                passwordResetCodeRepository.save(resetCode);
                throw new IllegalArgumentException("Too many wrong attempts. Please request a new code.");
            }
            passwordResetCodeRepository.save(resetCode);
            throw new IllegalArgumentException(INVALID_CODE_MESSAGE);
        }

        return resetCode;
    }
}
