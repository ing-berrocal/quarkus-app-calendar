package com.calendario.app.model.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EmpresaRequest(
        @NotBlank @Size(max = 10) String tenant,
        @NotBlank @Size(max = 100) String nit,
        @NotBlank @Size(max = 100) String razonSocial,
        @NotBlank @Email @Size(max = 100) String correoElectronico) {
}
