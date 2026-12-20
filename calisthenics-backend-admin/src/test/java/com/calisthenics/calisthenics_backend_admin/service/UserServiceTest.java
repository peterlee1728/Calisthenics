package com.calisthenics.calisthenics_backend_admin.service;

import com.calisthenics.calisthenics_backend_common.dto.CreateUserDto;
import com.calisthenics.calisthenics_backend_common.dto.UpdateUserDto;
import com.calisthenics.calisthenics_backend_common.dto.UserDto;
import com.calisthenics.calisthenics_backend_common.entity.User;
import com.calisthenics.calisthenics_backend_common.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    private static final String ADMIN_EMAIL = "admin@example.com";

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @InjectMocks
    private UserService userService;

    @Test
    void createUserSavesActiveUserWithConvertedFields() {
        stubAdmin();
        when(passwordEncoder.encode("Welcome123!")).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenAnswer(call -> call.getArgument(0));

        UserDto result = userService.createUser(createRequest(), ADMIN_EMAIL);

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        User user = saved.getValue();
        assertThat(user.getStatus()).isEqualTo(User.Status.Active);
        assertThat(user.getUserRole()).isEqualTo(User.Role.Instructor);
        assertThat(user.getUserHeight()).isEqualByComparingTo("1.75");
        assertThat(user.getUserPasswordHash()).isEqualTo("hashed");
        assertThat(user.getUserJoinDate()).isEqualTo(LocalDate.now());
        assertThat(user.getCreatedBy()).isEqualTo(1);
        assertThat(user.getUserEcName()).isNull();
        assertThat(result.getRole()).isEqualTo("Trainer");
        assertThat(result.getHeight()).isEqualByComparingTo("175");
        assertThat(result.getBmi()).isEqualByComparingTo("22.9");
    }

    @Test
    void createUserRejectsDuplicateEmail() {
        when(userRepository.existsByUserEmail("jane@example.com")).thenReturn(true);

        assertStatus(() -> userService.createUser(createRequest(), ADMIN_EMAIL), HttpStatus.CONFLICT);
        verify(userRepository, never()).save(any());
    }

    @Test
    void updateUserChangesFieldsButNotStatusOrPassword() {
        User existing = existingUser();
        existing.setStatus(User.Status.Inactive);
        stubAdmin();
        when(userRepository.findById(5)).thenReturn(Optional.of(existing));
        when(userRepository.findByUserEmail("jane@example.com")).thenReturn(Optional.of(existing));
        when(userRepository.saveAndFlush(existing)).thenReturn(existing);

        userService.updateUser(5, updateRequest(), ADMIN_EMAIL);

        assertThat(existing.getUserFn()).isEqualTo("Janet");
        assertThat(existing.getUserRole()).isEqualTo(User.Role.Member);
        assertThat(existing.getModifiedBy()).isEqualTo(1);
        assertThat(existing.getStatus()).isEqualTo(User.Status.Inactive);
        assertThat(existing.getUserPasswordHash()).isEqualTo("old-hash");
    }

    @Test
    void updateUserThrowsNotFound() {
        when(userRepository.findById(99)).thenReturn(Optional.empty());

        assertStatus(() -> userService.updateUser(99, updateRequest(), ADMIN_EMAIL), HttpStatus.NOT_FOUND);
        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    void updateUserRejectsAnotherUsersEmail() {
        when(userRepository.findById(5)).thenReturn(Optional.of(existingUser()));
        when(userRepository.findByUserEmail("jane@example.com"))
                .thenReturn(Optional.of(User.builder().userId(6).build()));

        assertStatus(() -> userService.updateUser(5, updateRequest(), ADMIN_EMAIL), HttpStatus.CONFLICT);
        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    void hideUserSetsInactiveWithoutDeleting() {
        User existing = existingUser();
        stubAdmin();
        when(userRepository.findById(5)).thenReturn(Optional.of(existing));
        when(userRepository.saveAndFlush(existing)).thenReturn(existing);

        UserDto result = userService.hideUser(5, ADMIN_EMAIL);

        assertThat(result.getStatus()).isEqualTo(User.Status.Inactive);
        assertThat(existing.getModifiedBy()).isEqualTo(1);
        verify(userRepository, never()).delete(any());
        verify(userRepository, never()).deleteById(any());
    }

    @Test
    void activateUserSetsActive() {
        User existing = existingUser();
        existing.setStatus(User.Status.Inactive);
        stubAdmin();
        when(userRepository.findById(5)).thenReturn(Optional.of(existing));
        when(userRepository.saveAndFlush(existing)).thenReturn(existing);

        assertThat(userService.activateUser(5, ADMIN_EMAIL).getStatus()).isEqualTo(User.Status.Active);
    }

    @Test
    void hideUserThrowsNotFound() {
        when(userRepository.findById(99)).thenReturn(Optional.empty());

        assertStatus(() -> userService.hideUser(99, ADMIN_EMAIL), HttpStatus.NOT_FOUND);
    }

    @Test
    void hideUserRejectsOwnAccount() {
        stubAdmin();

        assertStatus(() -> userService.hideUser(1, ADMIN_EMAIL), HttpStatus.BAD_REQUEST);
        verify(userRepository, never()).saveAndFlush(any());
    }

    private void stubAdmin() {
        when(userRepository.findByUserEmail(ADMIN_EMAIL))
                .thenReturn(Optional.of(User.builder().userId(1).build()));
    }

    private static void assertStatus(Runnable action, HttpStatus expected) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        exception -> assertThat(exception.getStatusCode()).isEqualTo(expected));
    }

    private static CreateUserDto createRequest() {
        return CreateUserDto.builder()
                .firstName("Jane").lastName("Doe").gender(User.Gender.Female).age(30)
                .email(" jane@example.com ").mobile("0123456789").emergencyName("")
                .weight(new BigDecimal("70")).height(new BigDecimal("175"))
                .role("Trainer").password("Welcome123!")
                .build();
    }

    private static UpdateUserDto updateRequest() {
        return UpdateUserDto.builder()
                .firstName("Janet").lastName("Doe").gender(User.Gender.Female).age(31)
                .email("jane@example.com").mobile("0123456789").role("User")
                .build();
    }

    private static User existingUser() {
        return User.builder()
                .userId(5).userFn("Jane").userLn("Doe").userRole(User.Role.Instructor)
                .userEmail("jane@example.com").userPasswordHash("old-hash")
                .build();
    }
}
