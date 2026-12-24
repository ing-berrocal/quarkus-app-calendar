package com.calendario.app.model;

import java.time.LocalDateTime;

public record Empresa(
        Long id,
        String tenant,
        String nit,
        String razonSocial,
        String correoElectronico,
        LocalDateTime fechaRegistro) {
}
