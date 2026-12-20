package com.calisthenics.calisthenics_backend_common.dto;

import com.calisthenics.calisthenics_backend_common.entity.User;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** A user as the admin UI reads it. Empty fields are left out so the form keeps its own blanks. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UserDto {

    private Integer id;
    private String firstName;
    private String lastName;
    private User.Gender gender;
    private Integer age;
    private String email;
    private String mobile;
    private String emergencyName;
    private String emergencyPhone;
    private BigDecimal weight;
    private BigDecimal height; // centimetres
    private BigDecimal bmi; // Computed field
    private String role; // Admin, Trainer or User
    private User.Status status;
    private LocalDate joinDate;
    private LocalDateTime lastLogin;
    private LocalDateTime createdAt;
    private Integer createdBy;
    private LocalDateTime modifiedAt;
    private Integer modifiedBy;
}
