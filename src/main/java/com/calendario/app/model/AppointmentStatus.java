package com.calendario.app.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

@Schema(
        description = "Appointment status, returned as a Spanish description. New appointments are Creada.",
        enumeration = {"Creada", "Confirmada", "Cancelada", "No presentado", "Atendida"})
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

    public boolean isActive() {
        return this == CREATED || this == CONFIRMED;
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
