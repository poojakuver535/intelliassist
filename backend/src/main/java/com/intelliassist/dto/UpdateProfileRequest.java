package com.intelliassist.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @NotBlank(message = "Full name is required") @Size(min = 2, max = 100) String fullName,
        @Size(max = 20) @Pattern(regexp = "^$|^[0-9+()\\-\\s]{6,20}$", message = "Phone number is not valid") String phone,
        @Size(max = 100) String company) {
}
