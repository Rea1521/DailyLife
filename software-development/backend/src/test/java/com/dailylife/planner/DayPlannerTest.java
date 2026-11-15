package com.dailylife.planner;

import static org.assertj.core.api.Assertions.assertThat;

import com.dailylife.planner.DayPlanner.Candidate;
import com.dailylife.planner.DayPlanner.Interval;
import com.dailylife.planner.DayPlanner.Placement;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** FR-PLAN scheduling rule. Times are UTC on one day for readability. */
class DayPlannerTest {

    private static Instant at(int hour, int minute) {
        return Instant.parse(String.format("2026-11-12T%02d:%02d:00Z", hour, minute));
    }

    private static final Instant START = at(8, 0);
    private static final Instant END = at(18, 0);

    @Test
    @DisplayName("Tasks go into free time around events, most important first")
    void placesAroundEvents() {
        UUID high = UUID.randomUUID();
        UUID low = UUID.randomUUID();
        var plan = DayPlanner.plan(START, END,
                List.of(new Interval(at(8, 0), at(9, 0)), new Interval(at(9, 30), at(12, 0))),
                List.of(new Candidate(low, 1, null, 30), new Candidate(high, 3, null, 60)));

        assertThat(plan.unscheduled()).isEmpty();
        // 09:00 - 09:30 is too short for the 60-minute high-priority task, so it starts at 12:00;
        // the 30-minute low-priority task then fits the 09:00 gap.
        assertThat(plan.placements()).containsExactly(
                new Placement(low, at(9, 0), at(9, 30), false),
                new Placement(high, at(12, 0), at(13, 0), false));
    }

    @Test
    @DisplayName("A task due today is finished before its due time when a gap allows")
    void respectsDueTime() {
        UUID due = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        var plan = DayPlanner.plan(START, END, List.of(),
                List.of(new Candidate(other, 3, null, 120), new Candidate(due, 2, at(11, 0), 60)));
        assertThat(plan.placements()).containsExactly(
                new Placement(other, at(8, 0), at(10, 0), false),
                new Placement(due, at(10, 0), at(11, 0), false));
    }

    @Test
    @DisplayName("When it cannot finish before the due time it is still placed, flagged late")
    void flagsLate() {
        UUID due = UUID.randomUUID();
        var plan = DayPlanner.plan(START, END, List.of(new Interval(at(8, 0), at(10, 30))),
                List.of(new Candidate(due, 2, at(11, 0), 60)));
        assertThat(plan.placements()).containsExactly(new Placement(due, at(10, 30), at(11, 30), true));
    }

    @Test
    @DisplayName("What does not fit is reported, never dropped or overlapped")
    void reportsUnscheduled() {
        UUID fits = UUID.randomUUID();
        UUID tooLong = UUID.randomUUID();
        var plan = DayPlanner.plan(at(16, 0), END, List.of(new Interval(at(16, 30), at(17, 30))),
                List.of(new Candidate(tooLong, 3, null, 90), new Candidate(fits, 1, null, 30)));
        assertThat(plan.unscheduled()).containsExactly(tooLong);
        assertThat(plan.placements()).containsExactly(new Placement(fits, at(16, 0), at(16, 30), false));
    }

    @Test
    @DisplayName("Overlapping and out-of-window events are handled; an ended day plans nothing")
    void freeTime() {
        assertThat(DayPlanner.freeTime(START, END, List.of(
                new Interval(at(7, 0), at(8, 30)), new Interval(at(10, 0), at(12, 0)),
                new Interval(at(11, 0), at(13, 0)), new Interval(at(17, 30), at(19, 0)))))
                .containsExactly(new Interval(at(8, 30), at(10, 0)), new Interval(at(13, 0), at(17, 30)));
        UUID id = UUID.randomUUID();
        var plan = DayPlanner.plan(END, END, List.of(), List.of(new Candidate(id, 3, null, 30)));
        assertThat(plan.placements()).isEmpty();
        assertThat(plan.unscheduled()).containsExactly(id);
    }
}
