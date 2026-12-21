package com.calendario.app.model.request;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;

import com.calendario.app.model.AvailabilityRuleRecurrence;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;

public class ServiceAvailabilityRuleRequest {

    @NotNull
    private AvailabilityRuleRecurrence recurrenceType;
    private LocalDate date;
    private DayOfWeek dayOfWeek;
    private LocalTime startTime;
    private LocalTime endTime;

    @AssertTrue(message = "The recurrence and blocked time range are invalid")
    public boolean isConfigurationValid() {
        if (recurrenceType == null) {
            return false;
        }

        boolean recurrenceIsValid = switch (recurrenceType) {
            case DATE -> date != null && dayOfWeek == null;
            case WEEKLY -> date == null && dayOfWeek != null;
        };
        boolean timeRangeIsValid = (startTime == null && endTime == null)
                || (startTime != null && endTime != null && startTime.isBefore(endTime));
        return recurrenceIsValid && timeRangeIsValid;
    }

    public AvailabilityRuleRecurrence getRecurrenceType() {
        return recurrenceType;
    }

    public void setRecurrenceType(AvailabilityRuleRecurrence recurrenceType) {
        this.recurrenceType = recurrenceType;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public DayOfWeek getDayOfWeek() {
        return dayOfWeek;
    }

    public void setDayOfWeek(DayOfWeek dayOfWeek) {
        this.dayOfWeek = dayOfWeek;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }
}
