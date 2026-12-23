package com.calendario.app.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import com.calendario.app.exception.AppointmentException;
import com.calendario.app.model.AppointmentStatistics;
import com.calendario.app.model.AppointmentDailyStatistics;
import com.calendario.persistence.appointment.AppointmentDailyCount;
import com.calendario.persistence.appointment.AppointmentMonthlyCount;
import com.calendario.persistence.appointment.AppointmentRepository;

import io.quarkus.test.InjectMock;
import io.quarkus.test.component.QuarkusComponentTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

@QuarkusComponentTest
class AppointmentStatisticsManagerTest {

    @Inject
    AppointmentStatisticsManager manager;

    @InjectMock
    AppointmentRepository repository;

    @Test
    void groupsPartialRangeAcrossYearsAndFillsEmptyMonths() {
        LocalDate start = LocalDate.of(2025, 12, 15);
        LocalDate end = LocalDate.of(2026, 2, 10);
        when(repository.getMonthlyCounts(start, end)).thenReturn(List.of(
                new AppointmentMonthlyCount(2026, 2, "CREATED", 3),
                new AppointmentMonthlyCount(2025, 12, "CONFIRMED", 2),
                new AppointmentMonthlyCount(2025, 12, "CREATED", 1)));

        assertEquals(List.of(
                new AppointmentStatistics(2025, 12, 2, 1),
                new AppointmentStatistics(2026, 1, 0, 0),
                new AppointmentStatistics(2026, 2, 0, 3)),
                manager.getStatistics(null, "2025-12-15", "2026-02-10"));
        verify(repository).getMonthlyCounts(start, end);
    }

    @Test
    void monthUsesEntireMonthOfCurrentYear() {
        YearMonth february = YearMonth.of(LocalDate.now().getYear(), 2);
        when(repository.getMonthlyCounts(february.atDay(1), february.atEndOfMonth())).thenReturn(List.of());
        assertEquals(List.of(new AppointmentStatistics(february.getYear(), 2, 0, 0)),
                manager.getStatistics("2", null, null));
        verify(repository).getMonthlyCounts(february.atDay(1), february.atEndOfMonth());
    }

    @Test
    void rejectsInvalidFiltersWithoutQuerying() {
        String[][] invalid = {
            {null, null, null}, {"0", null, null}, {"13", null, null}, {"x", null, null},
            {"1", "2026-01-01", "2026-01-31"}, {null, "2026-01-01", null},
            {null, null, "2026-01-01"}, {null, "2026-02-30", "2026-03-01"},
            {null, "2026-1-01", "2026-03-01"}, {null, "0000-01-01", "2026-03-01"},
            {null, "2026-03-01", "2026-02-28"}
        };
        for (String[] filter : invalid) {
            assertThrows(AppointmentException.class,
                    () -> manager.getStatistics(filter[0], filter[1], filter[2]));
        }
        verifyNoInteractions(repository);
    }

    @Test
    void dailyCountsIncludeEmptyDaysAndLeapDayInOrder() {
        LocalDate start = LocalDate.of(2024, 2, 1);
        LocalDate end = LocalDate.of(2024, 2, 29);
        when(repository.getDailyCounts(start, end)).thenReturn(List.of(
                new AppointmentDailyCount(end, 3),
                new AppointmentDailyCount(start, 2)));

        List<AppointmentDailyStatistics> result = manager.getDailyStatistics("2", "2024");
        assertEquals(29, result.size());
        assertEquals(new AppointmentDailyStatistics(1, 2), result.get(0));
        assertEquals(new AppointmentDailyStatistics(2, 0), result.get(1));
        assertEquals(new AppointmentDailyStatistics(29, 3), result.get(28));
        verify(repository).getDailyCounts(start, end);
    }

    @Test
    void dailyCountsDefaultToCurrentYear() {
        YearMonth selected = YearMonth.of(LocalDate.now().getYear(), 4);
        when(repository.getDailyCounts(selected.atDay(1), selected.atEndOfMonth())).thenReturn(List.of());
        assertEquals(30, manager.getDailyStatistics("4", null).size());
        verify(repository).getDailyCounts(selected.atDay(1), selected.atEndOfMonth());
    }

    @Test
    void dailyCountsRejectInvalidMonthAndYear() {
        String[][] invalid = {
            {null, null}, {"0", null}, {"13", null}, {"x", null},
            {"1", ""}, {"1", "x"}, {"1", "0"}, {"1", "10000"}
        };
        for (String[] filter : invalid) {
            assertThrows(AppointmentException.class, () -> manager.getDailyStatistics(filter[0], filter[1]));
        }
        verifyNoInteractions(repository);
    }
}
