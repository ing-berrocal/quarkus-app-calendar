package com.calendario.app.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum AppointmentStatus {
    CREATED("Creada"),
    CONFIRMED("Confirmada"),
    CANCELLED("Cancelada"),
    NO_SHOW("No presentado"),
    ATTENDED("Atendida");

    private final String descripcion;

    AppointmentStatus(String descripcion) {
        this.descripcion = descripcion;
    }

    // Texto en español para respuestas JSON; name() es lo que se persiste.
    @JsonValue
    public String getDescripcion() {
        return descripcion;
    }

    @JsonCreator
    public static AppointmentStatus fromValue(String value) {
        for (AppointmentStatus e : values()) {
            if (e.name().equalsIgnoreCase(value) || e.descripcion.equalsIgnoreCase(value)) {
                return e;
            }
        }
        throw new IllegalArgumentException("Estado de cita inválido: " + value);
    }
}
