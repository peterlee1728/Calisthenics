package com.calisthenics.calisthenics_backend_common.dto;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateExerciseProgressionDto {

    @NotNull(message = "Exercise is required")
    private Integer exerciseId;

    @NotBlank(message = "Progression is required")
    @Size(max = 100, message = "Progression must not exceed 100 characters")
    private String progressionName;

    @NotNull(message = "Sequence order is required")
    @Min(value = 1, message = "Sequence order must be at least 1")
    private Integer sequenceOrder;
}
