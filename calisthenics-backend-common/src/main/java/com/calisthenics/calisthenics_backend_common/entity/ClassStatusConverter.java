package com.calisthenics.calisthenics_backend_common.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** CLASSES.STATUS holds Y (Active), N (Inactive) or C (Cancelled). */
@Converter(autoApply = false)
public class ClassStatusConverter implements AttributeConverter<CalisthenicsClass.Status, String> {

    @Override
    public String convertToDatabaseColumn(CalisthenicsClass.Status status) {
        if (status == null) {
            return null;
        }
        return switch (status) {
            case Active -> "Y";
            case Inactive -> "N";
            case Cancelled -> "C";
        };
    }

    @Override
    public CalisthenicsClass.Status convertToEntityAttribute(String dbValue) {
        if (dbValue == null) {
            return null;
        }
        return switch (dbValue) {
            case "Y" -> CalisthenicsClass.Status.Active;
            case "N" -> CalisthenicsClass.Status.Inactive;
            case "C" -> CalisthenicsClass.Status.Cancelled;
            default -> throw new IllegalArgumentException("Unknown status: " + dbValue);
        };
    }
}
