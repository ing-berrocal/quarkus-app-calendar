/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.calendario.app.model;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 *
 * @author ITPB-RH
 */
public record Appointment
(       Long id,
        LocalDate date, 
        LocalTime startTime,
        LocalTime endTime,
        Long serviceId,
        Long employeeId,
        Long customerId,
        String tenant,
        AppointmentStatus status
        ){

    public Appointment(Long id, LocalDate date, LocalTime startTime, LocalTime endTime,
            Long serviceId, Long employeeId, Long customerId) {
        this(id, date, startTime, endTime, serviceId, employeeId, customerId, null, null);
    }

    public Appointment(Long id, LocalDate date, LocalTime startTime, LocalTime endTime,
            Long serviceId, Long employeeId, Long customerId, AppointmentStatus status) {
        this(id, date, startTime, endTime, serviceId, employeeId, customerId, null, status);
    }

    public LocalTime time() {
        return startTime;
    }
}
