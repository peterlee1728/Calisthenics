package com.calisthenics.calisthenics_backend_admin.controller;

import com.calisthenics.calisthenics_backend_admin.service.UserService;
import com.calisthenics.calisthenics_backend_common.dto.CreateUserDto;
import com.calisthenics.calisthenics_backend_common.dto.UserDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Checks the JSON contract with the React admin user screens. */
@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock
    private UserService userService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new UserController(userService)).build();
    }

    @Test
    void createAcceptsThePayloadTheUserFormSends() throws Exception {
        when(userService.createUser(any(), eq("admin@example.com")))
                .thenReturn(UserDto.builder().id(7).build());

        // Numbers arrive as strings, blanks as "", plus a "bmi" field the server ignores
        mockMvc.perform(post("/api/users")
                        .principal(new UsernamePasswordAuthenticationToken("admin@example.com", null))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Jane","lastName":"Doe","gender":"Female","age":"30",
                                 "email":"jane@example.com","mobile":"0123456789","emergencyName":"",
                                 "emergencyPhone":"","weight":"","height":"","role":"User",
                                 "password":"Welcome123!","bmi":"-"}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.weight").doesNotExist());

        ArgumentCaptor<CreateUserDto> request = ArgumentCaptor.forClass(CreateUserDto.class);
        verify(userService).createUser(request.capture(), any());
        assertThat(request.getValue().getAge()).isEqualTo(30);
        assertThat(request.getValue().getWeight()).isNull();
        assertThat(request.getValue().getHeight()).isNull();
    }

    @Test
    void createReturnsErrorMessageForInvalidInput() throws Exception {
        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"","lastName":"Doe","gender":"Female","age":"30",
                                 "email":"jane@example.com","mobile":"1","password":"Welcome123!"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("First name is required"));

        verifyNoInteractions(userService);
    }

    @Test
    void listRejectsUnknownStatus() throws Exception {
        mockMvc.perform(get("/api/users").param("status", "Gone"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid value for status"));
    }
}
