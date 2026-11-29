package com.calisthenics.calisthenics_backend_common.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ResetPasswordRequestDto {

    @NotBlank(message = "Email is required")
    @Email(message = "Email should be valid")
    private String email;

    @NotBlank(message = "Code is required")
    @Pattern(regexp = "\\d{6}", message = "Code must be 6 digits")
    private String code;

    @NotBlank(message = "New password is required")
    @Size(min = 10, message = "New password must be at least 10 characters")
    private String newPassword;

    @NotBlank(message = "Confirm password is required")
    @Size(min = 10, message = "Confirm password must be at least 10 characters")
    private String confirmPassword;
}
