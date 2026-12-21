package com.calendario.app.model;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;

public record ServiceAvailabilityRule(
        Long id,
        Long serviceId,
        AvailabilityRuleRecurrence recurrenceType,
        LocalDate date,
        DayOfWeek dayOfWeek,
        LocalTime startTime,
        LocalTime endTime) {

    public boolean blocks(LocalDate queryDate, LocalTime slotStart, LocalTime slotEnd) {
        if (!appliesOn(queryDate)) {
            return false;
        }
        if (startTime == null) {
            return true;
        }
        return slotStart.isBefore(endTime) && slotEnd.isAfter(startTime);
    }

    public boolean overlapsApplicability(ServiceAvailabilityRule other) {
        if (recurrenceType == AvailabilityRuleRecurrence.DATE
                && other.recurrenceType == AvailabilityRuleRecurrence.DATE) {
            return date.equals(other.date);
        }
        if (recurrenceType == AvailabilityRuleRecurrence.DATE) {
            return date.getDayOfWeek() == other.dayOfWeek;
        }
        if (other.recurrenceType == AvailabilityRuleRecurrence.DATE) {
            return other.date.getDayOfWeek() == dayOfWeek;
        }
        return dayOfWeek == other.dayOfWeek;
    }

    private boolean appliesOn(LocalDate queryDate) {
        if (queryDate == null) {
            return false;
        }
        return switch (recurrenceType) {
            case DATE -> queryDate.equals(date);
            case WEEKLY -> queryDate.getDayOfWeek() == dayOfWeek;
        };
    }
}
