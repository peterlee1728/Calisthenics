package com.calisthenics.calisthenics_backend_common.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * A 6-digit password reset code sent by email.
 * Only the BCrypt hash of the code is stored.
 */
@Entity
@Table(name = "[PASSWORD_RESET_CODE]", schema = "dbo")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PasswordResetCode {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "RESET_CODE_ID")
    private Integer resetCodeId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "USER_ID", nullable = false)
    private User user;

    @Column(name = "CODE_HASH", nullable = false, length = 255)
    private String codeHash;

    @Column(name = "EXPIRES_AT", nullable = false)
    private LocalDateTime expiresAt;

    @Column(name = "ATTEMPTS", nullable = false)
    @Builder.Default
    private Integer attempts = 0;

    @Column(name = "USED", nullable = false)
    @Builder.Default
    private Boolean used = false;

    @Column(name = "CREATED_AT")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (attempts == null) {
            attempts = 0;
        }
        if (used == null) {
            used = false;
        }
    }
}
