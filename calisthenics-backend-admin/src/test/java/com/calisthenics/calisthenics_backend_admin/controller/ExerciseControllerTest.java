package com.calisthenics.calisthenics_backend_admin.controller;

import com.calisthenics.calisthenics_backend_admin.service.ExerciseService;
import com.calisthenics.calisthenics_backend_common.dto.CreateExerciseDto;
import com.calisthenics.calisthenics_backend_common.dto.ExerciseDto;
import com.calisthenics.calisthenics_backend_common.entity.Exercise;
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

/** Checks the JSON contract with the React admin exercise screens. */
@ExtendWith(MockitoExtension.class)
class ExerciseControllerTest {

    @Mock
    private ExerciseService exerciseService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ExerciseController(exerciseService)).build();
    }

    @Test
    void createAcceptsThePayloadTheExerciseFormSends() throws Exception {
        when(exerciseService.createExercise(any(), eq("admin@example.com")))
                .thenReturn(ExerciseDto.builder().exerciseId(7).status(Exercise.Status.Active).build());

        // The form also sends a status, which is ignored; the image arrives as base64
        mockMvc.perform(post("/api/exercises")
                        .principal(new UsernamePasswordAuthenticationToken("admin@example.com", null))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"exerciseName":"Push-ups","exerciseDescription":"Chest",
                                 "exerciseDifficulty":"Beginner","exerciseImage":"AQID","status":"Active"}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.exerciseId").value(7))
                .andExpect(jsonPath("$.status").value("Active"));

        ArgumentCaptor<CreateExerciseDto> request = ArgumentCaptor.forClass(CreateExerciseDto.class);
        verify(exerciseService).createExercise(request.capture(), any());
        assertThat(request.getValue().getExerciseImage()).containsExactly(1, 2, 3);
    }

    @Test
    void createReturnsErrorMessageForInvalidInput() throws Exception {
        mockMvc.perform(post("/api/exercises")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"exerciseName":"","exerciseDifficulty":"Beginner"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Exercise name is required"));

        verifyNoInteractions(exerciseService);
    }

    @Test
    void listRejectsUnknownStatus() throws Exception {
        mockMvc.perform(get("/api/exercises").param("status", "Gone"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid value for status"));
    }
}
