package com.calisthenics.calisthenics_backend_common.dto;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

/** The class form's payload. "day" and "duration" are ignored; both are derived on the server. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateClassDto {

    @NotBlank(message = "Class name is required")
    @Size(max = 100, message = "Class name must not exceed 100 characters")
    private String name;

    private String description;

    @NotNull(message = "Class date is required")
    private LocalDate date;

    @NotNull(message = "Class start time is required")
    private LocalTime startTime;

    /** 00:00 means midnight at the end of the class date. */
    @NotNull(message = "Class end time is required")
    private LocalTime endTime;

    @NotBlank(message = "Class location is required")
    @Size(max = 100, message = "Class location must not exceed 100 characters")
    private String location;

    /** Defaults to 0. */
    @DecimalMin(value = "0.0", message = "Price must be positive")
    @Digits(integer = 8, fraction = 2, message = "Price must have at most 8 digits and 2 decimals")
    private BigDecimal price;
}
