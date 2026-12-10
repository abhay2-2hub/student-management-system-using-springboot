package com.sms.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "session_years")
public class SessionYear {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "session_start_year", nullable = false)
    private LocalDate sessionStartYear;

    @Column(name = "session_end_year", nullable = false)
    private LocalDate sessionEndYear;

    public SessionYear() {
    }

    public SessionYear(LocalDate sessionStartYear, LocalDate sessionEndYear) {
        this.sessionStartYear = sessionStartYear;
        this.sessionEndYear = sessionEndYear;
    }

    public String getLabel() {
        return sessionStartYear + " to " + sessionEndYear;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDate getSessionStartYear() {
        return sessionStartYear;
    }

    public void setSessionStartYear(LocalDate sessionStartYear) {
        this.sessionStartYear = sessionStartYear;
    }

    public LocalDate getSessionEndYear() {
        return sessionEndYear;
    }

    public void setSessionEndYear(LocalDate sessionEndYear) {
        this.sessionEndYear = sessionEndYear;
    }
}
