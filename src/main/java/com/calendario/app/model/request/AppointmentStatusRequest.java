package com.calendario.app.model.request;

import org.eclipse.microprofile.openapi.annotations.media.Schema;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class AppointmentStatusRequest {

    @NotNull
    @Positive
    private Long appointmentId;

    @NotBlank
    @Schema(
            description = "Appointment status name or Spanish description; case-insensitive.",
            enumeration = {"CREATED", "CONFIRMED", "CANCELLED", "NO_SHOW", "ATTENDED",
                    "Creada", "Confirmada", "Cancelada", "No presentado", "Atendida"},
            example = "CONFIRMED")
    private String status;

    @NotBlank
    private String note;

    public void setAppointmentId(Long appointmentId) {
        this.appointmentId = appointmentId;
    }

    public Long getAppointmentId() {
        return appointmentId;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getStatus() {
        return status;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public String getNote() {
        return note;
    }
}