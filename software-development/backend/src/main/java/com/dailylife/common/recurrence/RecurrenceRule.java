package com.dailylife.common.recurrence;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

/**
 * The subset of RFC 5545 RRULE that DailyLife's repeat picker produces (DEC-11):
 * FREQ=DAILY|WEEKLY|MONTHLY|YEARLY, INTERVAL, BYDAY (weekly), BYMONTHDAY (monthly, 1..31 or -1), UNTIL, COUNT.
 *
 * <p>Occurrences are generated in local wall-clock time in the series timezone, so a 09:00 series stays at 09:00
 * across daylight-saving changes (BR-07). A local time that does not exist (spring forward) moves forward by the
 * length of the gap; a local time that occurs twice (fall back) uses the first instance. Months without the requested
 * day, and 29 February in non-leap years, are skipped as RFC 5545 requires.
 */
public final class RecurrenceRule {

    public enum Frequency { DAILY, WEEKLY, MONTHLY, YEARLY }

    private static final int MAX_ITERATIONS = 20_000;
    private static final DateTimeFormatter UNTIL_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final DateTimeFormatter UNTIL_UTC = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'");

    private final Frequency frequency;
    private final int interval;
    private final Set<DayOfWeek> byDay;      // weekly only; empty = weekday of the start
    private final Integer byMonthDay;        // monthly only; null = day of the start; -1 = last day
    private final LocalDate untilDate;       // inclusive, in the series timezone
    private final Instant untilInstant;      // inclusive
    private final Integer count;

    private RecurrenceRule(Frequency frequency, int interval, Set<DayOfWeek> byDay, Integer byMonthDay,
                           LocalDate untilDate, Instant untilInstant, Integer count) {
        this.frequency = frequency;
        this.interval = interval;
        this.byDay = byDay;
        this.byMonthDay = byMonthDay;
        this.untilDate = untilDate;
        this.untilInstant = untilInstant;
        this.count = count;
    }

    /** Parses an RRULE string such as {@code FREQ=WEEKLY;BYDAY=MO,WE;UNTIL=20270228}. */
    public static RecurrenceRule parse(String rrule) {
        if (rrule == null || rrule.isBlank()) {
            throw new InvalidRecurrenceException("Repeat rule is empty.");
        }
        String text = rrule.trim();
        if (text.toUpperCase(Locale.ROOT).startsWith("RRULE:")) {
            text = text.substring(6);
        }
        Frequency freq = null;
        int interval = 1;
        Set<DayOfWeek> byDay = EnumSet.noneOf(DayOfWeek.class);
        Integer byMonthDay = null;
        LocalDate untilDate = null;
        Instant untilInstant = null;
        Integer count = null;

        for (String part : text.split(";")) {
            if (part.isBlank()) continue;
            int eq = part.indexOf('=');
            if (eq <= 0) throw new InvalidRecurrenceException("Malformed repeat rule part: " + part);
            String key = part.substring(0, eq).trim().toUpperCase(Locale.ROOT);
            String value = part.substring(eq + 1).trim().toUpperCase(Locale.ROOT);
            switch (key) {
                case "FREQ" -> {
                    try {
                        freq = Frequency.valueOf(value);
                    } catch (IllegalArgumentException e) {
                        throw new InvalidRecurrenceException("Unsupported frequency: " + value);
                    }
                }
                case "INTERVAL" -> interval = positiveInt(value, "INTERVAL", 1, 999);
                case "BYDAY" -> {
                    for (String d : value.split(",")) byDay.add(day(d.trim()));
                }
                case "BYMONTHDAY" -> {
                    int v = parseInt(value, "BYMONTHDAY");
                    if (!(v == -1 || (v >= 1 && v <= 31))) {
                        throw new InvalidRecurrenceException("BYMONTHDAY must be 1-31 or -1.");
                    }
                    byMonthDay = v;
                }
                case "UNTIL" -> {
                    try {
                        if (value.length() == 8) {
                            untilDate = LocalDate.parse(value, UNTIL_DATE);
                        } else {
                            untilInstant = LocalDateTime.parse(value, UNTIL_UTC).toInstant(ZoneOffset.UTC);
                        }
                    } catch (DateTimeParseException e) {
                        throw new InvalidRecurrenceException("UNTIL must be YYYYMMDD or YYYYMMDDTHHMMSSZ.");
                    }
                }
                case "COUNT" -> count = positiveInt(value, "COUNT", 1, 1000);
                case "WKST" -> {
                    if (!"MO".equals(value)) throw new InvalidRecurrenceException("Only WKST=MO is supported.");
                }
                default -> throw new InvalidRecurrenceException("Unsupported repeat option: " + key);
            }
        }
        if (freq == null) throw new InvalidRecurrenceException("Repeat rule needs FREQ.");
        if (!byDay.isEmpty() && freq != Frequency.WEEKLY) {
            throw new InvalidRecurrenceException("BYDAY is only supported with FREQ=WEEKLY.");
        }
        if (byMonthDay != null && freq != Frequency.MONTHLY) {
            throw new InvalidRecurrenceException("BYMONTHDAY is only supported with FREQ=MONTHLY.");
        }
        if (count != null && (untilDate != null || untilInstant != null)) {
            throw new InvalidRecurrenceException("Use either COUNT or UNTIL, not both.");
        }
        return new RecurrenceRule(freq, interval, byDay, byMonthDay, untilDate, untilInstant, count);
    }

    public Optional<Integer> count() {
        return Optional.ofNullable(count);
    }

    /** First occurrence strictly after {@code after}, or empty if the series has ended. */
    public Optional<ZonedDateTime> nextAfter(ZonedDateTime start, Instant after) {
        List<ZonedDateTime> one = generate(start, after, null, 1);
        return one.isEmpty() ? Optional.empty() : Optional.of(one.get(0));
    }

    /** Occurrences with {@code from <= t < to}, at most {@code limit}. COUNT is applied from the start. */
    public List<ZonedDateTime> between(ZonedDateTime start, Instant from, Instant to, int limit) {
        return generate(start, from.minusNanos(1), to, limit);
    }

    /** True if {@code instant} is itself an occurrence of the series. */
    public boolean isOccurrence(ZonedDateTime start, Instant instant) {
        return nextAfter(start, instant.minusNanos(1)).map(z -> z.toInstant().equals(instant)).orElse(false);
    }

    private List<ZonedDateTime> generate(ZonedDateTime start, Instant afterExclusive, Instant toExclusive, int limit) {
        ZoneId zone = start.getZone();
        LocalDateTime base = start.toLocalDateTime();
        List<ZonedDateTime> out = new ArrayList<>();
        int produced = 0;   // occurrences since the start, for COUNT
        for (int period = 0, guard = 0; guard < MAX_ITERATIONS; period++) {
            List<LocalDateTime> candidates = candidates(base, period);
            if (candidates == null) break;
            for (LocalDateTime local : candidates) {
                guard++;
                if (local.isBefore(base)) continue;
                ZonedDateTime z = ZonedDateTime.ofLocal(local, zone, null);
                if (beyondUntil(z)) return out;
                produced++;
                if (count != null && produced > count) return out;
                Instant t = z.toInstant();
                if (toExclusive != null && !t.isBefore(toExclusive)) return out;
                if (t.isAfter(afterExclusive)) {
                    out.add(z);
                    if (out.size() >= limit) return out;
                }
            }
            if (candidates.isEmpty()) guard++;
        }
        return out;
    }

    private boolean beyondUntil(ZonedDateTime z) {
        if (untilDate != null) return z.toLocalDate().isAfter(untilDate);
        if (untilInstant != null) return z.toInstant().isAfter(untilInstant);
        return false;
    }

    /** Local date-times produced in the {@code period}-th interval after the start, in order. */
    private List<LocalDateTime> candidates(LocalDateTime base, int period) {
        long step = (long) period * interval;
        return switch (frequency) {
            case DAILY -> List.of(base.plusDays(step));
            case WEEKLY -> {
                LocalDate weekStart = base.toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                        .plusWeeks(step);
                Set<DayOfWeek> days = byDay.isEmpty() ? Set.of(base.getDayOfWeek()) : byDay;
                List<LocalDateTime> list = new ArrayList<>();
                for (DayOfWeek d : new TreeSet<>(days)) {
                    list.add(weekStart.plusDays(d.getValue() - 1L).atTime(base.toLocalTime()));
                }
                yield list;
            }
            case MONTHLY -> {
                LocalDate firstOfMonth = base.toLocalDate().withDayOfMonth(1).plusMonths(step);
                int wanted = byMonthDay != null ? byMonthDay : base.getDayOfMonth();
                int length = firstOfMonth.lengthOfMonth();
                if (wanted == -1) {
                    yield List.of(firstOfMonth.withDayOfMonth(length).atTime(base.toLocalTime()));
                }
                yield wanted <= length
                        ? List.of(firstOfMonth.withDayOfMonth(wanted).atTime(base.toLocalTime()))
                        : List.of();
            }
            case YEARLY -> {
                int year = base.getYear() + (int) step;
                if (year > 9999) yield null;
                LocalDate firstOfMonth = LocalDate.of(year, base.getMonth(), 1);
                yield base.getDayOfMonth() <= firstOfMonth.lengthOfMonth()
                        ? List.of(firstOfMonth.withDayOfMonth(base.getDayOfMonth()).atTime(base.toLocalTime()))
                        : List.of();
            }
        };
    }

    private static DayOfWeek day(String code) {
        return switch (code) {
            case "MO" -> DayOfWeek.MONDAY;
            case "TU" -> DayOfWeek.TUESDAY;
            case "WE" -> DayOfWeek.WEDNESDAY;
            case "TH" -> DayOfWeek.THURSDAY;
            case "FR" -> DayOfWeek.FRIDAY;
            case "SA" -> DayOfWeek.SATURDAY;
            case "SU" -> DayOfWeek.SUNDAY;
            default -> throw new InvalidRecurrenceException("Unknown day in BYDAY: " + code);
        };
    }

    private static int parseInt(String v, String name) {
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException e) {
            throw new InvalidRecurrenceException(name + " must be a number.");
        }
    }

    private static int positiveInt(String v, String name, int min, int max) {
        int n = parseInt(v, name);
        if (n < min || n > max) throw new InvalidRecurrenceException(name + " must be between " + min + " and " + max + ".");
        return n;
    }

}
