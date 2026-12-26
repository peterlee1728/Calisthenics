package com.calisthenics.calisthenics_backend_common.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** PROGRESSIONS.STATUS holds Y (Active) or N (Inactive). */
@Converter(autoApply = false)
public class ProgressionStatusConverter implements AttributeConverter<Progression.Status, String> {

    @Override
    public String convertToDatabaseColumn(Progression.Status status) {
        if (status == null) {
            return null;
        }
        return switch (status) {
            case Active -> "Y";
            case Inactive -> "N";
        };
    }

    @Override
    public Progression.Status convertToEntityAttribute(String dbValue) {
        if (dbValue == null) {
            return null;
        }
        return switch (dbValue) {
            case "Y" -> Progression.Status.Active;
            case "N" -> Progression.Status.Inactive;
            default -> throw new IllegalArgumentException("Unknown status: " + dbValue);
        };
    }
}
