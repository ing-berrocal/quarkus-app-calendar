package com.calendario.app.service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.calendario.app.exception.AppointmentException;
import com.calendario.app.model.AppointmentStatistics;
import com.calendario.app.model.AppointmentStatus;
import com.calendario.persistence.appointment.AppointmentMonthlyCount;
import com.calendario.persistence.appointment.AppointmentRepository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class AppointmentStatisticsManager {

    @Inject
    AppointmentRepository appointmentRepository;

    public List<AppointmentStatistics> getStatistics(String month, String startDate, String endDate) {
        LocalDate start;
        LocalDate end;
        if (month != null && startDate == null && endDate == null) {
            int monthNumber;
            try {
                monthNumber = Integer.parseInt(month);
            } catch (NumberFormatException e) {
                throw new AppointmentException("Month must be an integer between 1 and 12");
            }
            if (monthNumber < 1 || monthNumber > 12) {
                throw new AppointmentException("Month must be an integer between 1 and 12");
            }
            YearMonth selected = YearMonth.of(LocalDate.now().getYear(), monthNumber);
            start = selected.atDay(1);
            end = selected.atEndOfMonth();
        } else if (month == null && startDate != null && endDate != null) {
            start = parseDate(startDate);
            end = parseDate(endDate);
            if (start.isAfter(end)) {
                throw new AppointmentException("startDate must not be after endDate");
            }
        } else {
            throw new AppointmentException("Provide either month or both startDate and endDate");
        }

        Map<YearMonth, long[]> totals = new HashMap<>();
        for (AppointmentMonthlyCount row : appointmentRepository.getMonthlyCounts(start, end)) {
            YearMonth period = YearMonth.of(row.year(), row.month());
            long[] counts = totals.computeIfAbsent(period, ignored -> new long[2]);
            if (AppointmentStatus.CONFIRMED.name().equals(row.status())) {
                counts[0] = row.count();
            } else if (AppointmentStatus.CREATED.name().equals(row.status())) {
                counts[1] = row.count();
            }
        }

        List<AppointmentStatistics> result = new ArrayList<>();
        YearMonth last = YearMonth.from(end);
        for (YearMonth period = YearMonth.from(start); !period.isAfter(last); period = period.plusMonths(1)) {
            long[] counts = totals.get(period);
            result.add(new AppointmentStatistics(period.getYear(), period.getMonthValue(),
                    counts == null ? 0 : counts[0], counts == null ? 0 : counts[1]));
        }
        return result;
    }

    private LocalDate parseDate(String value) {
        try {
            if (!value.matches("\\d{4}-\\d{2}-\\d{2}")) {
                throw new AppointmentException("Dates must use the format YYYY-MM-DD");
            }
            LocalDate date = LocalDate.parse(value);
            if (date.getYear() == 0) {
                throw new AppointmentException("Date year must be greater than zero");
            }
            return date;
        } catch (DateTimeParseException e) {
            throw new AppointmentException("Dates must use the format YYYY-MM-DD and be valid dates");
        }
    }
}
