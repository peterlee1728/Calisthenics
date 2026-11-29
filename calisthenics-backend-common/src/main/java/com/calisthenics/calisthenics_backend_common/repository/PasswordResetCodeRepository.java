package com.calisthenics.calisthenics_backend_common.repository;

import com.calisthenics.calisthenics_backend_common.entity.PasswordResetCode;
import com.calisthenics.calisthenics_backend_common.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PasswordResetCodeRepository extends JpaRepository<PasswordResetCode, Integer> {

    /**
     * The newest code that has not been used yet for this user.
     */
    Optional<PasswordResetCode> findFirstByUserAndUsedFalseOrderByCreatedAtDesc(User user);

    /**
     * All unused codes for this user (used to cancel older codes when a new one is sent).
     */
    List<PasswordResetCode> findByUserAndUsedFalse(User user);
}
