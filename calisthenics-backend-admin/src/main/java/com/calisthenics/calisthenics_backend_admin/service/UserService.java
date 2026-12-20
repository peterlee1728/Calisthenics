package com.calisthenics.calisthenics_backend_admin.service;

import com.calisthenics.calisthenics_backend_common.dto.CreateUserDto;
import com.calisthenics.calisthenics_backend_common.dto.UpdateUserDto;
import com.calisthenics.calisthenics_backend_common.dto.UserDto;
import com.calisthenics.calisthenics_backend_common.entity.User;
import com.calisthenics.calisthenics_backend_common.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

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

    /**
     * All users, or only those with the given status.
     */
    @Transactional(readOnly = true)
    public List<UserDto> getUsers(User.Status status) {
        Sort sort = Sort.by("userId");
        List<User> users = status == null
                ? userRepository.findAll(sort)
                : userRepository.findByStatus(status, sort);
        return users.stream().map(UserService::toDto).toList();
    }

    @Transactional(readOnly = true)
    public UserDto getUser(Integer id) {
        return toDto(findUser(id));
    }

    /**
     * Replaces the editable fields of a user. Status, password and join date are not changed here.
     * Throws 404 if the user does not exist, 409 if the email belongs to someone else.
     */
    @Transactional
    public UserDto updateUser(Integer id, UpdateUserDto request, String adminEmail) {
        User user = findUser(id);

        String email = request.getEmail().trim();
        userRepository.findByUserEmail(email)
                .filter(other -> !other.getUserId().equals(id))
                .ifPresent(other -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, DUPLICATE_EMAIL_MESSAGE);
                });
        // Look up the admin before changing the user, in case the admin is editing their own email
        Integer modifiedBy = adminId(adminEmail);

        user.setUserFn(request.getFirstName().trim());
        user.setUserLn(request.getLastName().trim());
        user.setUserGender(request.getGender());
        user.setUserAge(request.getAge());
        user.setUserEmail(email);
        user.setUserMobile(request.getMobile().trim());
        user.setUserEcName(blankToNull(request.getEmergencyName()));
        user.setUserEcPhno(blankToNull(request.getEmergencyPhone()));
        user.setUserWeight(request.getWeight());
        user.setUserHeight(toMetres(request.getHeight()));
        if (request.getRole() != null) {
            user.setUserRole(toRole(request.getRole()));
        }
        user.setModifiedBy(modifiedBy);

        // Flush so @PreUpdate has set MODIFIED_AT before the response is built
        return toDto(userRepository.saveAndFlush(user));
    }

    /**
     * Soft delete: marks the user Inactive. The row is never removed.
     */
    @Transactional
    public UserDto hideUser(Integer id, String adminEmail) {
        if (id.equals(adminId(adminEmail))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You cannot deactivate your own account");
        }
        return setStatus(id, User.Status.Inactive, adminEmail);
    }

    @Transactional
    public UserDto activateUser(Integer id, String adminEmail) {
        return setStatus(id, User.Status.Active, adminEmail);
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private User findUser(Integer id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private UserDto setStatus(Integer id, User.Status status, String adminEmail) {
        User user = findUser(id);
        user.setStatus(status);
        user.setModifiedBy(adminId(adminEmail));
        return toDto(userRepository.saveAndFlush(user));
    }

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
