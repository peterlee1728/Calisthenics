package com.calisthenics.calisthenics_backend_admin.controller;

import com.calisthenics.calisthenics_backend_admin.service.ExerciseProgressionService;
import com.calisthenics.calisthenics_backend_common.dto.ExerciseProgressionDto;
import com.calisthenics.calisthenics_backend_common.entity.ExerciseProgression;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Checks the JSON contract with the React admin exercise-progression screens. */
@ExtendWith(MockitoExtension.class)
class ExerciseProgressionControllerTest {

    @Mock
    private ExerciseProgressionService service;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ExerciseProgressionController(service)).build();
    }

    @Test
    void createAcceptsThePayloadTheFormSends() throws Exception {
        when(service.createExerciseProgression(any(), eq("admin@example.com")))
                .thenReturn(ExerciseProgressionDto.builder().exerciseProgressionId(7)
                        .status(ExerciseProgression.Status.Active).build());

        mockMvc.perform(post("/api/exercise-progressions")
                        .principal(new UsernamePasswordAuthenticationToken("admin@example.com", null))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"exerciseId":2,"progressionName":"Dead hang","sequenceOrder":1}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.exerciseProgressionId").value(7))
                .andExpect(jsonPath("$.status").value("Active"));
    }

    @Test
    void createReturnsErrorMessageForInvalidInput() throws Exception {
        mockMvc.perform(post("/api/exercise-progressions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"exerciseId":2,"progressionName":"Dead hang","sequenceOrder":0}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Sequence order must be at least 1"));

        verifyNoInteractions(service);
    }

    @Test
    void listRejectsUnknownStatus() throws Exception {
        mockMvc.perform(get("/api/exercise-progressions").param("status", "Gone"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid value for status"));
    }
}
