package com.calisthenics.calisthenics_backend_common.dto;

import com.calisthenics.calisthenics_backend_common.entity.User;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateUserDto {

    @NotBlank(message = "First name is required")
    @Size(max = 50, message = "First name must not exceed 50 characters")
    private String firstName;

    @NotBlank(message = "Last name is required")
    @Size(max = 50, message = "Last name must not exceed 50 characters")
    private String lastName;

    @NotNull(message = "Gender is required")
    private User.Gender gender;

    @NotNull(message = "Age is required")
    @Min(value = 1, message = "Age must be at least 1")
    @Max(value = 150, message = "Age must not exceed 150")
    private Integer age;

    @NotBlank(message = "Email is required")
    @Email(message = "Email should be valid")
    @Size(max = 100, message = "Email must not exceed 100 characters")
    private String email;

    @NotBlank(message = "Mobile number is required")
    @Size(max = 20, message = "Mobile number must not exceed 20 characters")
    private String mobile;

    @Size(max = 100, message = "Emergency contact name must not exceed 100 characters")
    private String emergencyName;

    @Size(max = 20, message = "Emergency contact phone must not exceed 20 characters")
    private String emergencyPhone;

    @DecimalMin(value = "0.0", message = "Weight must be positive")
    @DecimalMax(value = "999.99", message = "Weight must not exceed 999.99 kg")
    private BigDecimal weight;

    /** In centimetres, as the admin UI shows it. Stored in metres. */
    @DecimalMin(value = "0.0", message = "Height must be positive")
    @DecimalMax(value = "300.0", message = "Height must not exceed 300 cm")
    private BigDecimal height;

    /** UI role name: Admin, Trainer or User. Defaults to User. */
    @Pattern(regexp = "Admin|Trainer|User", message = "Role must be Admin, Trainer or User")
    private String role;

    @NotBlank(message = "Password is required")
    @Size(min = 10, max = 72, message = "Password must be 10 to 72 characters")
    private String password;
}
