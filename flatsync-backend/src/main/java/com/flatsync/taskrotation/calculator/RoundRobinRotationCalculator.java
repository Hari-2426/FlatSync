package com.flatsync.taskrotation.calculator;

import com.flatsync.taskrotation.enums.RecurrenceType;
import com.flatsync.taskrotation.enums.RecurrenceUnit;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * Deterministic Round Robin & Recurrence date calculator.
 * Preserves targetDayOfMonth (e.g. 31st -> Feb 28/29 -> Mar 31) and handles
 * timezone-aware occurrence advancement safely without floating state.
 */
@Component
public class RoundRobinRotationCalculator {

    public <T> Optional<T> pickMemberAtCursor(List<T> eligibleMembers, int cursor) {
        if (eligibleMembers == null || eligibleMembers.isEmpty()) {
            return Optional.empty();
        }
        int safeIndex = Math.floorMod(cursor, eligibleMembers.size());
        return Optional.of(eligibleMembers.get(safeIndex));
    }

    public int nextCursor(int currentCursor, int totalEligibleMembers) {
        if (totalEligibleMembers <= 0) {
            return 0;
        }
        return (Math.floorMod(currentCursor, totalEligibleMembers) + 1) % totalEligibleMembers;
    }

    public ZoneId resolveZone(String timezone) {
        if (timezone == null || timezone.isBlank()) {
            return ZoneId.of("Asia/Kolkata");
        }
        try {
            return ZoneId.of(timezone.trim());
        } catch (Exception ex) {
            return ZoneId.of("Asia/Kolkata");
        }
    }

    public List<Integer> parseDays(String csv) {
        if (csv == null || csv.isBlank()) {
            return List.of();
        }
        return Arrays.stream(csv.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(Integer::parseInt)
                .filter(d -> d >= 1 && d <= 7)
                .distinct()
                .sorted()
                .toList();
    }

    public String serializeDays(List<Integer> days) {
        if (days == null || days.isEmpty()) {
            return null;
        }
        return days.stream()
                .filter(d -> d != null && d >= 1 && d <= 7)
                .distinct()
                .sorted()
                .map(String::valueOf)
                .collect(Collectors.joining(","));
    }

    public Instant computeFirstOccurrence(
            RecurrenceType type,
            int interval,
            RecurrenceUnit unit,
            List<Integer> weeklyDays,
            Integer targetDayOfMonth,
            LocalDate startDate,
            LocalTime localDueTime,
            String timezone
    ) {
        ZoneId zone = resolveZone(timezone);
        LocalTime dueTime = localDueTime != null ? localDueTime : LocalTime.of(20, 0);
        int safeInterval = Math.max(1, interval);

        return switch (type) {
            case DAILY -> ZonedDateTime.of(startDate, dueTime, zone).toInstant();
            case WEEKLY -> {
                Set<Integer> sortedDays = new TreeSet<>(
                        (weeklyDays == null || weeklyDays.isEmpty())
                                ? List.of(startDate.getDayOfWeek().getValue())
                                : weeklyDays
                );
                LocalDate candidate = startDate;
                for (int i = 0; i < 8; i++) {
                    if (sortedDays.contains(candidate.getDayOfWeek().getValue())) {
                        yield ZonedDateTime.of(candidate, dueTime, zone).toInstant();
                    }
                    candidate = candidate.plusDays(1);
                }
                yield ZonedDateTime.of(startDate, dueTime, zone).toInstant();
            }
            case MONTHLY -> {
                int dom = targetDayOfMonth != null ? Math.max(1, Math.min(31, targetDayOfMonth)) : startDate.getDayOfMonth();
                YearMonth ym = YearMonth.from(startDate);
                LocalDate clamped = ym.atDay(Math.min(dom, ym.lengthOfMonth()));
                if (clamped.isBefore(startDate)) {
                    ym = ym.plusMonths(safeInterval);
                    clamped = ym.atDay(Math.min(dom, ym.lengthOfMonth()));
                }
                yield ZonedDateTime.of(clamped, dueTime, zone).toInstant();
            }
            case CUSTOM -> ZonedDateTime.of(startDate, dueTime, zone).toInstant();
        };
    }

    public Instant computeNextOccurrence(
            Instant currentOccurrence,
            RecurrenceType type,
            int interval,
            RecurrenceUnit unit,
            List<Integer> weeklyDays,
            Integer targetDayOfMonth,
            LocalTime localDueTime,
            String timezone
    ) {
        ZoneId zone = resolveZone(timezone);
        LocalTime dueTime = localDueTime != null ? localDueTime : LocalTime.of(20, 0);
        LocalDate currentDate = currentOccurrence.atZone(zone).toLocalDate();
        int safeInterval = Math.max(1, interval);

        return switch (type) {
            case DAILY -> ZonedDateTime.of(currentDate.plusDays(safeInterval), dueTime, zone).toInstant();
            case WEEKLY -> {
                Set<Integer> sortedDays = new TreeSet<>(
                        (weeklyDays == null || weeklyDays.isEmpty())
                                ? List.of(currentDate.getDayOfWeek().getValue())
                                : weeklyDays
                );
                int curDow = currentDate.getDayOfWeek().getValue();
                // Look for next selected weekday within the same ISO week
                for (Integer d : sortedDays) {
                    if (d > curDow) {
                        yield ZonedDateTime.of(currentDate.plusDays(d - curDow), dueTime, zone).toInstant();
                    }
                }
                // Advance safeInterval weeks to the first selected weekday of that week
                int firstDay = sortedDays.iterator().next();
                LocalDate startOfNextCycleWeek = currentDate.minusDays(curDow - 1L).plusWeeks(safeInterval);
                yield ZonedDateTime.of(startOfNextCycleWeek.plusDays(firstDay - 1L), dueTime, zone).toInstant();
            }
            case MONTHLY -> {
                int dom = targetDayOfMonth != null ? Math.max(1, Math.min(31, targetDayOfMonth)) : currentDate.getDayOfMonth();
                YearMonth nextYm = YearMonth.from(currentDate).plusMonths(safeInterval);
                int clampedDay = Math.min(dom, nextYm.lengthOfMonth());
                yield ZonedDateTime.of(nextYm.atDay(clampedDay), dueTime, zone).toInstant();
            }
            case CUSTOM -> {
                LocalDate next = (unit == RecurrenceUnit.WEEKS)
                        ? currentDate.plusWeeks(safeInterval)
                        : currentDate.plusDays(safeInterval);
                yield ZonedDateTime.of(next, dueTime, zone).toInstant();
            }
        };
    }

    public List<Instant> projectOccurrences(
            Instant startOccurrence,
            LocalDate endDate,
            RecurrenceType type,
            int interval,
            RecurrenceUnit unit,
            List<Integer> weeklyDays,
            Integer targetDayOfMonth,
            LocalTime localDueTime,
            String timezone,
            int maxCount
    ) {
        if (startOccurrence == null || maxCount <= 0) {
            return List.of();
        }
        ZoneId zone = resolveZone(timezone);
        List<Instant> result = new ArrayList<>();
        Instant cursor = startOccurrence;
        for (int i = 0; i < maxCount; i++) {
            if (endDate != null && cursor.atZone(zone).toLocalDate().isAfter(endDate)) {
                break;
            }
            result.add(cursor);
            cursor = computeNextOccurrence(cursor, type, interval, unit, weeklyDays, targetDayOfMonth, localDueTime, timezone);
        }
        return result;
    }

    public String formatFrequencyLabel(
            RecurrenceType type,
            int interval,
            RecurrenceUnit unit,
            List<Integer> weeklyDays,
            Integer targetDayOfMonth,
            LocalTime localDueTime
    ) {
        String timeStr = formatTime(localDueTime);
        return switch (type) {
            case DAILY -> (interval <= 1 ? "Every day" : "Every " + interval + " days") + " · " + timeStr;
            case WEEKLY -> {
                String prefix = interval <= 1 ? "Every " : "Every " + interval + " weeks on ";
                if (weeklyDays == null || weeklyDays.isEmpty()) {
                    yield (interval <= 1 ? "Weekly" : "Every " + interval + " weeks") + " · " + timeStr;
                }
                String names = weeklyDays.stream()
                        .map(d -> DayOfWeek.of(d).getDisplayName(TextStyle.FULL, Locale.ENGLISH))
                        .collect(Collectors.joining(", "));
                yield prefix + names + " · " + timeStr;
            }
            case MONTHLY -> {
                int dom = targetDayOfMonth != null ? targetDayOfMonth : 1;
                yield (interval <= 1 ? "Monthly" : "Every " + interval + " months")
                        + " on day " + dom + " · " + timeStr;
            }
            case CUSTOM -> "Every " + Math.max(1, interval) + " "
                    + (unit == RecurrenceUnit.WEEKS ? "week" : "day")
                    + (interval > 1 ? "s" : "") + " · " + timeStr;
        };
    }

    private String formatTime(LocalTime t) {
        if (t == null) return "8:00 PM";
        int h = t.getHour();
        int m = t.getMinute();
        String suffix = h >= 12 ? "PM" : "AM";
        int hr12 = h % 12 == 0 ? 12 : h % 12;
        return String.format("%d:%02d %s", hr12, m, suffix);
    }
}
