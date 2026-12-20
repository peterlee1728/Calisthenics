package com.calisthenics.calisthenics_backend_admin.security;

import com.calisthenics.calisthenics_backend_common.entity.User;
import com.calisthenics.calisthenics_backend_common.repository.UserRepository;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminUserDetailsServiceTest {

    @Mock
    private UserRepository userRepository;
    @InjectMocks
    private AdminUserDetailsService service;

    @ParameterizedTest
    @EnumSource(User.Status.class)
    void onlyActiveUsersAreEnabled(User.Status status) {
        when(userRepository.findByUserEmail("a@example.com")).thenReturn(Optional.of(
                User.builder().userEmail("a@example.com").userRole(User.Role.Admin).status(status).build()));

        assertThat(service.loadUserByUsername("a@example.com").isEnabled())
                .isEqualTo(status == User.Status.Active);
    }
}
