package com.calisthenics.calisthenics_backend_common.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** EXERCISES.STATUS holds Y (Active) or N (Inactive). */
@Converter(autoApply = false)
public class ExerciseStatusConverter implements AttributeConverter<Exercise.Status, String> {

    @Override
    public String convertToDatabaseColumn(Exercise.Status status) {
        if (status == null) {
            return null;
        }
        return switch (status) {
            case Active -> "Y";
            case Inactive -> "N";
        };
    }

    @Override
    public Exercise.Status convertToEntityAttribute(String dbValue) {
        if (dbValue == null) {
            return null;
        }
        return switch (dbValue) {
            case "Y" -> Exercise.Status.Active;
            case "N" -> Exercise.Status.Inactive;
            default -> throw new IllegalArgumentException("Unknown status: " + dbValue);
        };
    }
}
