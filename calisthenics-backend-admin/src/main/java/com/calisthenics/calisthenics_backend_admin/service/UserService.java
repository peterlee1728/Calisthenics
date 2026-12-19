package com.calisthenics.calisthenics_backend_admin.service;

import com.calisthenics.calisthenics_backend_common.dto.CreateUserDto;
import com.calisthenics.calisthenics_backend_common.dto.UserDto;
import com.calisthenics.calisthenics_backend_common.entity.User;
import com.calisthenics.calisthenics_backend_common.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class UserService {

    private static final String DUPLICATE_EMAIL_MESSAGE = "A user with this email already exists";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * Creates an active user. Throws 409 if the email is already registered.
     */
    @Transactional
    public UserDto createUser(CreateUserDto request, String adminEmail) {
        String email = request.getEmail().trim();
        if (userRepository.existsByUserEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, DUPLICATE_EMAIL_MESSAGE);
        }

        User user = User.builder()
                .userFn(request.getFirstName().trim())
                .userLn(request.getLastName().trim())
                .userGender(request.getGender())
                .userAge(request.getAge())
                .userEmail(email)
                .userMobile(request.getMobile().trim())
                .userEcName(blankToNull(request.getEmergencyName()))
                .userEcPhno(blankToNull(request.getEmergencyPhone()))
                .userWeight(request.getWeight())
                .userHeight(toMetres(request.getHeight()))
                .userRole(request.getRole() == null ? User.Role.Member : toRole(request.getRole()))
                .userJoinDate(LocalDate.now())
                .userPasswordHash(passwordEncoder.encode(request.getPassword()))
                .status(User.Status.Active)
                .createdBy(adminId(adminEmail))
                .build();

        return toDto(userRepository.save(user));
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    /** USER_ID of the logged-in admin, for CREATED_BY / MODIFIED_BY. */
    private Integer adminId(String adminEmail) {
        return userRepository.findByUserEmail(adminEmail)
                .map(User::getUserId)
                .orElse(null);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    /** The UI says Trainer and User where the database says Instructor and Member. */
    private static User.Role toRole(String uiRole) {
        return switch (uiRole) {
            case "Admin" -> User.Role.Admin;
            case "Trainer" -> User.Role.Instructor;
            default -> User.Role.Member;
        };
    }

    private static String toUiRole(User.Role role) {
        if (role == null) {
            return "User";
        }
        return switch (role) {
            case Admin -> "Admin";
            case Instructor -> "Trainer";
            case Member -> "User";
        };
    }

    /** Height comes in as centimetres; USER_HEIGHT is in metres (the BMI column depends on that). */
    private static BigDecimal toMetres(BigDecimal centimetres) {
        return centimetres == null ? null : centimetres.movePointLeft(2).setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal toCentimetres(BigDecimal metres) {
        return metres == null ? null : metres.movePointRight(2).setScale(0, RoundingMode.HALF_UP);
    }

    private static BigDecimal bmi(BigDecimal weight, BigDecimal metres) {
        if (weight == null || metres == null || metres.signum() <= 0) {
            return null;
        }
        return weight.divide(metres.multiply(metres), 1, RoundingMode.HALF_UP);
    }

    private static UserDto toDto(User user) {
        return UserDto.builder()
                .id(user.getUserId())
                .firstName(user.getUserFn())
                .lastName(user.getUserLn())
                .gender(user.getUserGender())
                .age(user.getUserAge())
                .email(user.getUserEmail())
                .mobile(user.getUserMobile())
                .emergencyName(user.getUserEcName())
                .emergencyPhone(user.getUserEcPhno())
                .weight(user.getUserWeight())
                .height(toCentimetres(user.getUserHeight()))
                .bmi(bmi(user.getUserWeight(), user.getUserHeight()))
                .role(toUiRole(user.getUserRole()))
                .status(user.getStatus())
                .joinDate(user.getUserJoinDate())
                .lastLogin(user.getUserLastLogin())
                .createdAt(user.getCreatedAt())
                .createdBy(user.getCreatedBy())
                .modifiedAt(user.getModifiedAt())
                .modifiedBy(user.getModifiedBy())
                .build();
    }
}
