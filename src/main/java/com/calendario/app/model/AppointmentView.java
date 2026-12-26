package com.calendario.app.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public record AppointmentView(
                Long id,
                LocalDate date,
                LocalTime appointmentTime,
                LocalTime appointmentTimeEnd,
                Long serviceId,
                Long employeeId,
                Long customerId,
                String fullName,
                String email,
                String telephoneNumber,
                String serviceName,
                boolean confirmed,
                AppointmentStatus status,
                String tenant) {

        public AppointmentView(Long id, LocalDate date, LocalTime appointmentTime, LocalTime appointmentTimeEnd,
                Long serviceId, Long employeeId, Long customerId, String fullName, String email,
                String telephoneNumber, String serviceName, boolean confirmed, AppointmentStatus status) {
                this(id, date, appointmentTime, appointmentTimeEnd, serviceId, employeeId, customerId,
                        fullName, email, telephoneNumber, serviceName, confirmed, status, null);
        }

        static DateTimeFormatter formatter12Hour = DateTimeFormatter.ofPattern("hh:mm a");

        public Integer getTime() {
                return appointmentTime.toSecondOfDay() / 60;
        }

        public String getTimeFormatted() {
                return appointmentTime.format(formatter12Hour);
        }

        public String getEndTimeFormatted() {
                return appointmentTimeEnd.format(formatter12Hour);
        }
}
