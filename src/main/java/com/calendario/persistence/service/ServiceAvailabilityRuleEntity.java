package com.calendario.persistence.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;

import com.calendario.app.model.AvailabilityRuleRecurrence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "service_availability_rule", schema = "public")
public class ServiceAvailabilityRuleEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = true)
    @JoinColumn(name = "service_id")
    private ServiceEntity service;

    @Enumerated(EnumType.STRING)
    @Column(name = "recurrence_type", nullable = false, length = 10)
    private AvailabilityRuleRecurrence recurrenceType;

    @Column(name = "specific_date")
    private LocalDate specificDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "day_of_week", length = 9)
    private DayOfWeek dayOfWeek;

    @Column(name = "start_time")
    private LocalTime startTime;

    @Column(name = "end_time")
    private LocalTime endTime;

    @Column(name = "tenant", length = 10)
    private String tenant;

    public Long getId() {
        return id;
    }

    public void setService(ServiceEntity service) {
        this.service = service;
    }

    public ServiceEntity getService() {
        return service;
    }

    public AvailabilityRuleRecurrence getRecurrenceType() {
        return recurrenceType;
    }

    public void setRecurrenceType(AvailabilityRuleRecurrence recurrenceType) {
        this.recurrenceType = recurrenceType;
    }

    public LocalDate getDate() {
        return specificDate;
    }

    public void setDate(LocalDate date) {
        this.specificDate = date;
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

    public String getTenant() {
        return tenant;
    }

    public void setTenant(String tenant) {
        this.tenant = tenant;
    }
}
