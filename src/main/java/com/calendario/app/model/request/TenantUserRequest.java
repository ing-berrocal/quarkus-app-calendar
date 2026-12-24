package com.calendario.app.model.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TenantUserRequest(
        @NotBlank @Size(max = 10) String tenant,
        @NotBlank String userId,
        @NotBlank @Email @Size(max = 100) String email) {
}
