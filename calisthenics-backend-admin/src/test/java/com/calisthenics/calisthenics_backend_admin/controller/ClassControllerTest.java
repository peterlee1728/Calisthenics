package com.calisthenics.calisthenics_backend_admin.controller;

import com.calisthenics.calisthenics_backend_admin.service.ClassService;
import com.calisthenics.calisthenics_backend_common.dto.ClassDto;
import com.calisthenics.calisthenics_backend_common.dto.CreateClassDto;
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

import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Checks the JSON contract with the React admin class screens. */
@ExtendWith(MockitoExtension.class)
class ClassControllerTest {

    @Mock
    private ClassService classService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ClassController(classService)).build();
    }

    @Test
    void createAcceptsThePayloadTheClassFormSends() throws Exception {
        when(classService.createClass(any(), eq("admin@example.com")))
                .thenReturn(ClassDto.builder().id(7).startTime(LocalTime.of(18, 0)).build());

        // Price arrives as a string, "day" and a translated "duration" are ignored
        mockMvc.perform(post("/api/classes")
                        .principal(new UsernamePasswordAuthenticationToken("admin@example.com", null))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Basics","description":"Intro","date":"2027-01-04",
                                 "startTime":"18:00","endTime":"19:30","location":"Hall A",
                                 "price":"15.50","day":"Monday","duration":"1 hr 30 min"}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.startTime").value("18:00"));

        ArgumentCaptor<CreateClassDto> request = ArgumentCaptor.forClass(CreateClassDto.class);
        verify(classService).createClass(request.capture(), any());
        assertThat(request.getValue().getEndTime()).isEqualTo(LocalTime.of(19, 30));
        assertThat(request.getValue().getPrice()).isEqualByComparingTo("15.50");
    }

    @Test
    void createReturnsErrorMessageForInvalidInput() throws Exception {
        mockMvc.perform(post("/api/classes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"","date":"2027-01-04","startTime":"18:00",
                                 "endTime":"19:00","location":"Hall A"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Class name is required"));

        verifyNoInteractions(classService);
    }

    @Test
    void listRejectsUnknownStatus() throws Exception {
        mockMvc.perform(get("/api/classes").param("status", "Gone"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid value for status"));
    }
}
