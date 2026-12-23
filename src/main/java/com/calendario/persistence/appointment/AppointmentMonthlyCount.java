package com.calendario.persistence.appointment;

public record AppointmentMonthlyCount(int year, int month, String status, long count) {
}
