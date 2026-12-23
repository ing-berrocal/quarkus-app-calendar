package com.calendario.persistence.appointment;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Map;
import java.util.Set;

import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

@QuarkusTest
@TestProfile(AppointmentStatisticsPostgresTest.DatabaseProfile.class)
@EnabledIfEnvironmentVariable(named = "APPOINTMENT_STATISTICS_DB_URL", matches = ".+")
class AppointmentStatisticsPostgresTest {

    public static class DatabaseProfile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            String url = System.getenv("APPOINTMENT_STATISTICS_DB_URL");
            if (url == null || url.isBlank()) {
                return Map.of();
            }
            return Map.of(
                    "quarkus.datasource.active", "true",
                    "quarkus.datasource.db-kind", "postgresql",
                    "quarkus.datasource.jdbc.url", url,
                    "quarkus.datasource.username", "statistics_test",
                    "quarkus.datasource.password", "statistics_test",
                    "quarkus.hibernate-orm.enabled", "true",
                    "quarkus.hibernate-orm.schema-management.strategy", "drop-and-create");
        }
    }

    @Inject
    AppointmentEntityRepository entities;

    @Inject
    AppointmentRepository repository;

    @Test
    @TestTransaction
    void countsOnlyMatchingStatesAndInclusiveDates() {
        insert(LocalDate.of(2025, 12, 14), "CONFIRMED");
        insert(LocalDate.of(2025, 12, 15), "CONFIRMED");
        insert(LocalDate.of(2025, 12, 31), "CREATED");
        insert(LocalDate.of(2026, 1, 1), "CREATED");
        insert(LocalDate.of(2026, 1, 1), "CREATED");
        insert(LocalDate.of(2026, 1, 1), "CANCELLED");
        insert(LocalDate.of(2026, 1, 2), "CONFIRMED");
        entities.flush();

        assertEquals(Set.of(
                new AppointmentMonthlyCount(2025, 12, "CONFIRMED", 1),
                new AppointmentMonthlyCount(2025, 12, "CREATED", 1),
                new AppointmentMonthlyCount(2026, 1, "CREATED", 2)),
                Set.copyOf(repository.getMonthlyCounts(LocalDate.of(2025, 12, 15), LocalDate.of(2026, 1, 1))));
        assertEquals(Set.of(
                new AppointmentDailyCount(LocalDate.of(2025, 12, 15), 1),
                new AppointmentDailyCount(LocalDate.of(2025, 12, 31), 1),
                new AppointmentDailyCount(LocalDate.of(2026, 1, 1), 2)),
                Set.copyOf(repository.getDailyCounts(LocalDate.of(2025, 12, 15), LocalDate.of(2026, 1, 1))));
    }

    private void insert(LocalDate date, String status) {
        AppointmentEntity appointment = new AppointmentEntity();
        appointment.setServiceInstance(1L);
        appointment.setAppointmentDate(date);
        appointment.setAppointmentTime(LocalTime.of(9, 0));
        appointment.setAppointmentTimeEnd(LocalTime.of(9, 30));
        appointment.setCreatedDate(LocalDateTime.of(2025, 1, 1, 0, 0));
        appointment.setUpdatedDate(LocalDateTime.of(2025, 1, 1, 0, 0));
        appointment.setStatus(status);
        entities.persist(appointment);
    }
}
