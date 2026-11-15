package com.dailylife.habits;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "habit_log")
class HabitLog {

    @Id
    private UUID id;

    @Column(name = "habit_id", nullable = false)
    private UUID habitId;

    @Column(name = "log_date", nullable = false)
    private LocalDate logDate;

    protected HabitLog() {
    }

    HabitLog(UUID habitId, LocalDate logDate) {
        this.id = UUID.randomUUID();
        this.habitId = habitId;
        this.logDate = logDate;
    }

    LocalDate getLogDate() { return logDate; }
}
