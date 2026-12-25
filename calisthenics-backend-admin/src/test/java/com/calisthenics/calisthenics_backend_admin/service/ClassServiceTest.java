package com.calisthenics.calisthenics_backend_admin.service;

import com.calisthenics.calisthenics_backend_common.dto.ClassDto;
import com.calisthenics.calisthenics_backend_common.dto.CreateClassDto;
import com.calisthenics.calisthenics_backend_common.dto.UpdateClassDto;
import com.calisthenics.calisthenics_backend_common.entity.CalisthenicsClass;
import com.calisthenics.calisthenics_backend_common.entity.User;
import com.calisthenics.calisthenics_backend_common.repository.ClassRepository;
import com.calisthenics.calisthenics_backend_common.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClassServiceTest {

    private static final String ADMIN_EMAIL = "admin@example.com";

    @Mock
    private ClassRepository classRepository;
    @Mock
    private UserRepository userRepository;
    @InjectMocks
    private ClassService classService;

    @Test
    void createClassSavesActiveClassWithDerivedDayAndDuration() {
        stubAdmin();
        when(classRepository.save(any(CalisthenicsClass.class))).thenAnswer(call -> call.getArgument(0));

        ClassDto result = classService.createClass(createRequest("18:00", "19:30"), ADMIN_EMAIL);

        ArgumentCaptor<CalisthenicsClass> saved = ArgumentCaptor.forClass(CalisthenicsClass.class);
        verify(classRepository).save(saved.capture());
        assertThat(saved.getValue().getStatus()).isEqualTo(CalisthenicsClass.Status.Active);
        assertThat(saved.getValue().getClassName()).isEqualTo("Basics");
        assertThat(saved.getValue().getClassDay()).isEqualTo("Monday");
        assertThat(saved.getValue().getCreatedBy()).isEqualTo(1);
        assertThat(result.getDuration()).isEqualTo(90);
    }

    @Test
    void createClassTreatsMidnightAsTheEndOfTheDay() {
        stubAdmin();
        when(classRepository.save(any(CalisthenicsClass.class))).thenAnswer(call -> call.getArgument(0));

        ClassDto result = classService.createClass(createRequest("23:00", "00:00"), ADMIN_EMAIL);

        assertThat(result.getDuration()).isEqualTo(60);
    }

    @Test
    void createClassRejectsEndTimeNotAfterStartTime() {
        assertStatus(() -> classService.createClass(createRequest("19:00", "19:00"), ADMIN_EMAIL),
                HttpStatus.BAD_REQUEST);
        verify(classRepository, never()).save(any());
    }

    @Test
    void updateClassChangesFieldsButNotStatus() {
        CalisthenicsClass existing = existingClass();
        existing.setStatus(CalisthenicsClass.Status.Inactive);
        stubAdmin();
        when(classRepository.findById(5)).thenReturn(Optional.of(existing));
        when(classRepository.saveAndFlush(existing)).thenReturn(existing);

        classService.updateClass(5, updateRequest(), ADMIN_EMAIL);

        assertThat(existing.getClassName()).isEqualTo("Advanced");
        assertThat(existing.getClassDay()).isEqualTo("Tuesday");
        assertThat(existing.getClassPrice()).isEqualByComparingTo("10");
        assertThat(existing.getModifiedBy()).isEqualTo(1);
        assertThat(existing.getStatus()).isEqualTo(CalisthenicsClass.Status.Inactive);
    }

    @Test
    void updateClassThrowsNotFound() {
        when(classRepository.findById(99)).thenReturn(Optional.empty());

        assertStatus(() -> classService.updateClass(99, updateRequest(), ADMIN_EMAIL), HttpStatus.NOT_FOUND);
        verify(classRepository, never()).saveAndFlush(any());
    }

    @Test
    void hideClassSetsInactiveWithoutDeleting() {
        CalisthenicsClass existing = existingClass();
        stubAdmin();
        when(classRepository.findById(5)).thenReturn(Optional.of(existing));
        when(classRepository.saveAndFlush(existing)).thenReturn(existing);

        ClassDto result = classService.hideClass(5, ADMIN_EMAIL);

        assertThat(result.getStatus()).isEqualTo(CalisthenicsClass.Status.Inactive);
        assertThat(existing.getModifiedBy()).isEqualTo(1);
        verify(classRepository, never()).delete(any());
        verify(classRepository, never()).deleteById(any());
    }

    @Test
    void activateClassSetsActive() {
        CalisthenicsClass existing = existingClass();
        existing.setStatus(CalisthenicsClass.Status.Inactive);
        stubAdmin();
        when(classRepository.findById(5)).thenReturn(Optional.of(existing));
        when(classRepository.saveAndFlush(existing)).thenReturn(existing);

        assertThat(classService.activateClass(5, ADMIN_EMAIL).getStatus())
                .isEqualTo(CalisthenicsClass.Status.Active);
    }

    @Test
    void hideClassThrowsNotFound() {
        when(classRepository.findById(99)).thenReturn(Optional.empty());

        assertStatus(() -> classService.hideClass(99, ADMIN_EMAIL), HttpStatus.NOT_FOUND);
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

    private static CreateClassDto createRequest(String start, String end) {
        return CreateClassDto.builder()
                .name(" Basics ").date(LocalDate.of(2027, 1, 4))
                .startTime(LocalTime.parse(start)).endTime(LocalTime.parse(end))
                .location("Hall A").price(new BigDecimal("15"))
                .build();
    }

    private static UpdateClassDto updateRequest() {
        return UpdateClassDto.builder()
                .name("Advanced").date(LocalDate.of(2027, 1, 5))
                .startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(10, 0))
                .location("Hall B")
                .build();
    }

    private static CalisthenicsClass existingClass() {
        return CalisthenicsClass.builder()
                .classId(5).className("Basics")
                .classDate(LocalDate.of(2027, 1, 4))
                .classStartTime(LocalTime.of(18, 0)).classEndTime(LocalTime.of(19, 0))
                .classPrice(new BigDecimal("10"))
                .build();
    }
}
