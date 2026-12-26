package com.queueless.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "token_counters",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_token_counter_service_date", columnNames = {"service_id", "counter_date"})
        })
public class TokenCounter {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_id", nullable = false)
    private CollegeService service;

    @Column(name = "counter_date", nullable = false)
    private LocalDate counterDate;

    @Column(name = "last_sequence", nullable = false)
    private int lastSequence = 0;

    public TokenCounter() {
    }

    public TokenCounter(CollegeService service, LocalDate counterDate, int lastSequence) {
        this.service = service;
        this.counterDate = counterDate;
        this.lastSequence = lastSequence;
    }

    public Long getId() {
        return id;
    }

    public CollegeService getService() {
        return service;
    }

    public void setService(CollegeService service) {
        this.service = service;
    }

    public LocalDate getCounterDate() {
        return counterDate;
    }

    public void setCounterDate(LocalDate counterDate) {
        this.counterDate = counterDate;
    }

    public int getLastSequence() {
        return lastSequence;
    }

    public void setLastSequence(int lastSequence) {
        this.lastSequence = lastSequence;
    }
}
