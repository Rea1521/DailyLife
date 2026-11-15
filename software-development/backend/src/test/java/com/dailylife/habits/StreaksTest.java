package com.dailylife.habits;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** FR-HAB streak rules. 12 Nov 2026 is a Thursday. */
class StreaksTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 12);

    private static LocalDate d(int day) {
        return LocalDate.of(2026, 11, day);
    }

    @Test
    @DisplayName("Daily: counts back from today when today is done")
    void dailyIncludingToday() {
        var r = Streaks.daily(Set.of(d(12), d(11), d(10), d(8)), TODAY);
        assertThat(r.current()).isEqualTo(3);
        assertThat(r.best()).isEqualTo(3);
    }

    @Test
    @DisplayName("Daily: today not done yet does not break the streak, but a missed yesterday does")
    void dailyTodayPending() {
        assertThat(Streaks.daily(Set.of(d(11), d(10)), TODAY).current()).isEqualTo(2);
        assertThat(Streaks.daily(Set.of(d(10), d(9)), TODAY).current()).isZero();
    }

    @Test
    @DisplayName("Daily: best streak is the longest run ever")
    void dailyBest() {
        var r = Streaks.daily(Set.of(d(1), d(2), d(3), d(4), d(6), d(12)), TODAY);
        assertThat(r.current()).isEqualTo(1);
        assertThat(r.best()).isEqualTo(4);
        assertThat(Streaks.daily(Set.of(), TODAY)).isEqualTo(new Streaks.Result(0, 0));
    }

    @Test
    @DisplayName("Weekly: consecutive weeks that reached the target; this week still open does not break it")
    void weekly() {
        // target 2 a week. Week of 26 Oct: 2, week of 2 Nov: 2, this week (9 Nov): 1 so far.
        Set<LocalDate> done = Set.of(LocalDate.of(2026, 10, 27), LocalDate.of(2026, 10, 30), d(3), d(7), d(10));
        var r = Streaks.weekly(done, 2, TODAY);
        assertThat(r.current()).isEqualTo(2);
        assertThat(r.best()).isEqualTo(2);
        // Reaching the target this week extends it.
        assertThat(Streaks.weekly(Set.of(LocalDate.of(2026, 10, 27), LocalDate.of(2026, 10, 30), d(3), d(7), d(10),
                d(12)), 2, TODAY).current()).isEqualTo(3);
    }

    @Test
    @DisplayName("Weekly: a week below target ends the streak")
    void weeklyBroken() {
        Set<LocalDate> done = Set.of(LocalDate.of(2026, 10, 27), LocalDate.of(2026, 10, 30), d(3), d(10), d(11));
        var r = Streaks.weekly(done, 2, TODAY);
        assertThat(r.current()).isEqualTo(1);   // only this week
        assertThat(r.best()).isEqualTo(1);
    }

    @Test
    @DisplayName("Weeks start on Monday")
    void weekStart() {
        assertThat(Streaks.weekStart(TODAY)).isEqualTo(d(9));
        assertThat(Streaks.weekStart(d(15))).isEqualTo(d(9));
        assertThat(Streaks.weekStart(d(9))).isEqualTo(d(9));
    }
}
