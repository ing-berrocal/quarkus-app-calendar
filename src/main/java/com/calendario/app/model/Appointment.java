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
        Long serviceInstanceId,
        Long customerId,
        AppointmentStatus status
        ){

    public Appointment(Long id, LocalDate date, LocalTime startTime, LocalTime endTime,
            Long serviceInstanceId, Long customerId) {
        this(id, date, startTime, endTime, serviceInstanceId, customerId, null);
    }

    public LocalTime time() {
        return startTime;
    }
}
