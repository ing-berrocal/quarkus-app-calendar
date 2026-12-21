package com.calendario.app.model;

import java.time.DayOfWeek;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServiceAvailabilityRuleTest {

    @Test
    void dateRuleOverlapsMatchingWeeklyRule() {
        LocalDate monday = LocalDate.of(2026, 12, 21);
        ServiceAvailabilityRule dateRule = new ServiceAvailabilityRule(
                1L, null, AvailabilityRuleRecurrence.DATE, monday, null, null, null);
        ServiceAvailabilityRule weeklyRule = new ServiceAvailabilityRule(
                2L, null, AvailabilityRuleRecurrence.WEEKLY, null, DayOfWeek.MONDAY, null, null);
        ServiceAvailabilityRule otherWeekdayRule = new ServiceAvailabilityRule(
                3L, null, AvailabilityRuleRecurrence.WEEKLY, null, DayOfWeek.TUESDAY, null, null);

        assertTrue(dateRule.overlapsApplicability(weeklyRule));
        assertTrue(weeklyRule.overlapsApplicability(dateRule));
        assertFalse(dateRule.overlapsApplicability(otherWeekdayRule));
    }

    @Test
    void dateRulesOverlapOnlyWhenTheyUseTheSameDate() {
        LocalDate date = LocalDate.of(2026, 12, 25);
        ServiceAvailabilityRule firstRule = new ServiceAvailabilityRule(
                1L, 2L, AvailabilityRuleRecurrence.DATE, date, null, null, null);
        ServiceAvailabilityRule matchingRule = new ServiceAvailabilityRule(
                2L, null, AvailabilityRuleRecurrence.DATE, date, null, null, null);
        ServiceAvailabilityRule otherRule = new ServiceAvailabilityRule(
                3L, null, AvailabilityRuleRecurrence.DATE, date.plusDays(1), null, null, null);

        assertTrue(firstRule.overlapsApplicability(matchingRule));
        assertFalse(firstRule.overlapsApplicability(otherRule));
    }

    @Test
    void weeklyRulesOverlapOnlyWhenTheyShareAWeekday() {
        ServiceAvailabilityRule mondayRule = new ServiceAvailabilityRule(
                1L, null, AvailabilityRuleRecurrence.WEEKLY, null, DayOfWeek.MONDAY, null, null);
        ServiceAvailabilityRule matchingMondayRule = new ServiceAvailabilityRule(
                2L, 4L, AvailabilityRuleRecurrence.WEEKLY, null, DayOfWeek.MONDAY, null, null);
        ServiceAvailabilityRule tuesdayRule = new ServiceAvailabilityRule(
                3L, 4L, AvailabilityRuleRecurrence.WEEKLY, null, DayOfWeek.TUESDAY, null, null);

        assertTrue(mondayRule.overlapsApplicability(matchingMondayRule));
        assertFalse(mondayRule.overlapsApplicability(tuesdayRule));
    }
}
