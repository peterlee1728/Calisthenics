package com.calisthenics.calisthenics_backend_common.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** EXERCISE_PROGRESSION.STATUS holds Y (Active) or N (Inactive). */
@Converter(autoApply = false)
public class ExerciseProgressionStatusConverter
        implements AttributeConverter<ExerciseProgression.Status, String> {

    @Override
    public String convertToDatabaseColumn(ExerciseProgression.Status status) {
        if (status == null) {
            return null;
        }
        return switch (status) {
            case Active -> "Y";
            case Inactive -> "N";
        };
    }

    @Override
    public ExerciseProgression.Status convertToEntityAttribute(String dbValue) {
        if (dbValue == null) {
            return null;
        }
        return switch (dbValue) {
            case "Y" -> ExerciseProgression.Status.Active;
            case "N" -> ExerciseProgression.Status.Inactive;
            default -> throw new IllegalArgumentException("Unknown status: " + dbValue);
        };
    }
}
