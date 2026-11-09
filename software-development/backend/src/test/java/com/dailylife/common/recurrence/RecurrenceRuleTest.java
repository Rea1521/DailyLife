package com.dailylife.common.recurrence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Recurrence edge cases from SADS 8.3 (TC-R06..TC-R12). */
class RecurrenceRuleTest {

    private static final String JHB = "Africa/Johannesburg";
    private static final String LDN = "Europe/London";

    private static ZonedDateTime z(String local, String zone) {
        return ZonedDateTime.of(LocalDateTime.parse(local), ZoneId.of(zone));
    }

    private static List<ZonedDateTime> first(String rule, ZonedDateTime start, int n) {
        return RecurrenceRule.parse(rule).between(start, start.toInstant(), start.plusYears(20).toInstant(), n);
    }

    private static List<String> locals(List<ZonedDateTime> list) {
        return list.stream().map(z -> z.toLocalDateTime().toString()).toList();
    }

    @Test
    void dailyAndInterval() {
        ZonedDateTime start = z("2026-11-09T06:00", JHB);
        assertThat(locals(first("FREQ=DAILY", start, 3)))
                .containsExactly("2026-11-09T06:00", "2026-11-10T06:00", "2026-11-11T06:00");
        assertThat(locals(first("FREQ=DAILY;INTERVAL=2", start, 2)))
                .containsExactly("2026-11-09T06:00", "2026-11-11T06:00");
    }

    @Test
    void weeklyOnChosenDays() {
        assertThat(locals(first("FREQ=WEEKLY;BYDAY=MO,WE,FR", z("2026-11-09T06:00", JHB), 4)))
                .containsExactly("2026-11-09T06:00", "2026-11-11T06:00", "2026-11-13T06:00", "2026-11-16T06:00");
        // Starting on a Wednesday skips the Monday of that first week
        assertThat(locals(first("FREQ=WEEKLY;BYDAY=MO,WE", z("2026-11-11T09:00", JHB), 3)))
                .containsExactly("2026-11-11T09:00", "2026-11-16T09:00", "2026-11-18T09:00");
        assertThat(locals(first("FREQ=WEEKLY;INTERVAL=2", z("2026-11-09T09:00", JHB), 2)))
                .containsExactly("2026-11-09T09:00", "2026-11-23T09:00");
    }

    @Test
    @DisplayName("TC-R06 spring forward: 01:30 does not exist, occurrence moves to 02:30 that day only")
    void springForward() {
        assertThat(locals(first("FREQ=DAILY", z("2027-03-27T01:30", LDN), 3)))
                .containsExactly("2027-03-27T01:30", "2027-03-28T02:30", "2027-03-29T01:30");
    }

    @Test
    @DisplayName("TC-R07 fall back: 01:30 happens twice, exactly one occurrence at the first instance")
    void fallBack() {
        List<ZonedDateTime> occ = first("FREQ=DAILY", z("2026-10-24T01:30", LDN), 3);
        assertThat(occ).hasSize(3);
        assertThat(occ.get(1).toLocalDateTime()).hasToString("2026-10-25T01:30");
        assertThat(occ.get(1).getOffset()).isEqualTo(ZoneOffset.ofHours(1));
    }

    @Test
    @DisplayName("BR-07 a 09:00 series stays at 09:00 local across the DST change")
    void keepsWallClockTime() {
        List<ZonedDateTime> occ = first("FREQ=WEEKLY", z("2027-03-22T09:00", LDN), 2);
        assertThat(locals(occ)).containsExactly("2027-03-22T09:00", "2027-03-29T09:00");
        assertThat(occ.get(0).getOffset()).isEqualTo(ZoneOffset.UTC);
        assertThat(occ.get(1).getOffset()).isEqualTo(ZoneOffset.ofHours(1));
    }

    @Test
    @DisplayName("TC-R08 monthly on the 31st skips short months; BYMONTHDAY=-1 gives the last day")
    void monthlyDay31() {
        ZonedDateTime start = z("2027-01-31T08:00", JHB);
        var from = z("2027-01-01T00:00", JHB).toInstant();
        var to = z("2027-07-01T00:00", JHB).toInstant();
        assertThat(locals(RecurrenceRule.parse("FREQ=MONTHLY").between(start, from, to, 50)))
                .containsExactly("2027-01-31T08:00", "2027-03-31T08:00", "2027-05-31T08:00");
        assertThat(locals(RecurrenceRule.parse("FREQ=MONTHLY;BYMONTHDAY=-1").between(start, from, to, 50)))
                .containsExactly("2027-01-31T08:00", "2027-02-28T08:00", "2027-03-31T08:00",
                        "2027-04-30T08:00", "2027-05-31T08:00", "2027-06-30T08:00");
    }

    @Test
    @DisplayName("TC-R09 yearly on 29 February occurs only in leap years")
    void leapDay() {
        assertThat(locals(first("FREQ=YEARLY", z("2028-02-29T09:00", JHB), 3)))
                .containsExactly("2028-02-29T09:00", "2032-02-29T09:00", "2036-02-29T09:00");
    }

    @Test
    @DisplayName("TC-R10/R11 UNTIL is inclusive; COUNT limits the series")
    void untilAndCount() {
        ZonedDateTime start = z("2026-11-09T06:00", JHB);
        assertThat(locals(first("FREQ=WEEKLY;BYDAY=MO,WE,FR;UNTIL=20261113", start, 10)))
                .containsExactly("2026-11-09T06:00", "2026-11-11T06:00", "2026-11-13T06:00");
        assertThat(first("FREQ=DAILY;UNTIL=20261110T040000Z", start, 10)).hasSize(2);
        assertThat(first("FREQ=DAILY;COUNT=3", start, 10)).hasSize(3);
        assertThat(RecurrenceRule.parse("FREQ=DAILY;COUNT=2").nextAfter(start, z("2026-11-10T07:00", JHB).toInstant()))
                .isEmpty();
    }

    @Test
    @DisplayName("TC-R12 the next occurrence after a late completion is the first one after now")
    void nextAfterLateCompletion() {
        ZonedDateTime start = z("2026-11-09T06:00", JHB);
        RecurrenceRule rule = RecurrenceRule.parse("FREQ=DAILY");
        assertThat(rule.nextAfter(start, z("2026-11-12T10:00", JHB).toInstant()).orElseThrow().toLocalDateTime())
                .hasToString("2026-11-13T06:00");
        assertThat(rule.isOccurrence(start, z("2026-11-12T06:00", JHB).toInstant())).isTrue();
        assertThat(rule.isOccurrence(start, z("2026-11-12T07:00", JHB).toInstant())).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "FREQ=HOURLY", "FREQ=DAILY;BYDAY=MO", "FREQ=WEEKLY;BYDAY=XX",
            "FREQ=MONTHLY;BYMONTHDAY=32", "FREQ=DAILY;COUNT=2;UNTIL=20270101", "INTERVAL=2",
            "FREQ=DAILY;INTERVAL=0", "FREQ=DAILY;FOO=1"})
    void rejectsUnsupportedRules(String rule) {
        assertThatThrownBy(() -> RecurrenceRule.parse(rule)).isInstanceOf(InvalidRecurrenceException.class);
    }
}
