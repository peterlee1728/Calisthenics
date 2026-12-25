package com.calisthenics.calisthenics_backend_admin.service;

import com.calisthenics.calisthenics_backend_common.dto.ClassDto;
import com.calisthenics.calisthenics_backend_common.dto.CreateClassDto;
import com.calisthenics.calisthenics_backend_common.dto.UpdateClassDto;
import com.calisthenics.calisthenics_backend_common.entity.CalisthenicsClass;
import com.calisthenics.calisthenics_backend_common.entity.User;
import com.calisthenics.calisthenics_backend_common.repository.ClassRepository;
import com.calisthenics.calisthenics_backend_common.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class ClassService {

    private final ClassRepository classRepository;
    private final UserRepository userRepository;

    /**
     * Creates an active class. Throws 400 if it does not end after it starts.
     */
    @Transactional
    public ClassDto createClass(CreateClassDto request, String adminEmail) {
        checkTimes(request.getStartTime(), request.getEndTime());

        CalisthenicsClass calisthenicsClass = CalisthenicsClass.builder()
                .className(request.getName().trim())
                .classDescription(blankToNull(request.getDescription()))
                .classDate(request.getDate())
                .classDay(dayName(request.getDate()))
                .classStartTime(request.getStartTime())
                .classEndTime(request.getEndTime())
                .classLocation(request.getLocation().trim())
                .classPrice(request.getPrice())
                .status(CalisthenicsClass.Status.Active)
                .createdBy(adminId(adminEmail))
                .build();

        return toDto(classRepository.save(calisthenicsClass));
    }

    /**
     * All classes, or only those with the given status.
     */
    @Transactional(readOnly = true)
    public List<ClassDto> getClasses(CalisthenicsClass.Status status) {
        Sort sort = Sort.by("classDate", "classStartTime", "classId");
        List<CalisthenicsClass> classes = status == null
                ? classRepository.findAll(sort)
                : classRepository.findByStatus(status, sort);
        return classes.stream().map(ClassService::toDto).toList();
    }

    @Transactional(readOnly = true)
    public ClassDto getClass(Integer id) {
        return toDto(findClass(id));
    }

    /**
     * Replaces the editable fields of a class. Status and image are not changed here.
     * Throws 404 if the class does not exist, 400 if it does not end after it starts.
     */
    @Transactional
    public ClassDto updateClass(Integer id, UpdateClassDto request, String adminEmail) {
        CalisthenicsClass calisthenicsClass = findClass(id);
        checkTimes(request.getStartTime(), request.getEndTime());

        calisthenicsClass.setClassName(request.getName().trim());
        calisthenicsClass.setClassDescription(blankToNull(request.getDescription()));
        calisthenicsClass.setClassDate(request.getDate());
        calisthenicsClass.setClassDay(dayName(request.getDate()));
        calisthenicsClass.setClassStartTime(request.getStartTime());
        calisthenicsClass.setClassEndTime(request.getEndTime());
        calisthenicsClass.setClassLocation(request.getLocation().trim());
        if (request.getPrice() != null) {
            calisthenicsClass.setClassPrice(request.getPrice());
        }
        calisthenicsClass.setModifiedBy(adminId(adminEmail));

        // Flush so @PreUpdate has set MODIFIED_AT before the response is built
        return toDto(classRepository.saveAndFlush(calisthenicsClass));
    }

    /**
     * Soft delete: marks the class Inactive. The row and its bookings are never removed.
     */
    @Transactional
    public ClassDto hideClass(Integer id, String adminEmail) {
        return setStatus(id, CalisthenicsClass.Status.Inactive, adminEmail);
    }

    @Transactional
    public ClassDto activateClass(Integer id, String adminEmail) {
        return setStatus(id, CalisthenicsClass.Status.Active, adminEmail);
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private CalisthenicsClass findClass(Integer id) {
        return classRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Class not found"));
    }

    private ClassDto setStatus(Integer id, CalisthenicsClass.Status status, String adminEmail) {
        CalisthenicsClass calisthenicsClass = findClass(id);
        calisthenicsClass.setStatus(status);
        calisthenicsClass.setModifiedBy(adminId(adminEmail));
        return toDto(classRepository.saveAndFlush(calisthenicsClass));
    }

    /** USER_ID of the logged-in admin, for CREATED_BY / MODIFIED_BY. */
    private Integer adminId(String adminEmail) {
        return userRepository.findByUserEmail(adminEmail)
                .map(User::getUserId)
                .orElse(null);
    }

    private static void checkTimes(LocalTime start, LocalTime end) {
        if (minutesBetween(start, end) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "End time must be after start time");
        }
    }

    /** An end time of 00:00 is the midnight that closes the day, as the class form offers it. */
    private static int minutesBetween(LocalTime start, LocalTime end) {
        int minutes = (int) Duration.between(start, end).toMinutes();
        return end.equals(LocalTime.MIDNIGHT) ? minutes + 24 * 60 : minutes;
    }

    private static String dayName(LocalDate date) {
        return date.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static ClassDto toDto(CalisthenicsClass calisthenicsClass) {
        return ClassDto.builder()
                .id(calisthenicsClass.getClassId())
                .name(calisthenicsClass.getClassName())
                .description(calisthenicsClass.getClassDescription())
                .date(calisthenicsClass.getClassDate())
                .day(calisthenicsClass.getClassDay())
                .startTime(calisthenicsClass.getClassStartTime())
                .endTime(calisthenicsClass.getClassEndTime())
                .duration(minutesBetween(calisthenicsClass.getClassStartTime(), calisthenicsClass.getClassEndTime()))
                .location(calisthenicsClass.getClassLocation())
                .price(calisthenicsClass.getClassPrice())
                .status(calisthenicsClass.getStatus())
                .createdAt(calisthenicsClass.getCreatedAt())
                .createdBy(calisthenicsClass.getCreatedBy())
                .modifiedAt(calisthenicsClass.getModifiedAt())
                .modifiedBy(calisthenicsClass.getModifiedBy())
                .build();
    }
}
