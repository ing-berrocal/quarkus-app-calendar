package com.calendario.persistence.appointment;

import java.time.LocalDate;

public record AppointmentDailyCount(LocalDate date, long count) {
}
