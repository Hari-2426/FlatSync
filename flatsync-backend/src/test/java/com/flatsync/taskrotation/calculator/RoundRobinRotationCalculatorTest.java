package com.flatsync.taskrotation.calculator;

import com.flatsync.taskrotation.enums.RecurrenceType;
import com.flatsync.taskrotation.enums.RecurrenceUnit;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoundRobinRotationCalculatorTest {

    private final RoundRobinRotationCalculator calc = new RoundRobinRotationCalculator();
    private final ZoneId ist = ZoneId.of("Asia/Kolkata");

    @Test
    void fourMemberRoundRobinWrapsDeterministically() {
        List<String> members = List.of("Nandan", "Hari", "Sai", "Rahul");
        int cursor = 0;
        assertEquals("Nandan", calc.pickMemberAtCursor(members, cursor).orElseThrow());
        cursor = calc.nextCursor(cursor, members.size());
        assertEquals("Hari", calc.pickMemberAtCursor(members, cursor).orElseThrow());
        cursor = calc.nextCursor(cursor, members.size());
        assertEquals("Sai", calc.pickMemberAtCursor(members, cursor).orElseThrow());
        cursor = calc.nextCursor(cursor, members.size());
        assertEquals("Rahul", calc.pickMemberAtCursor(members, cursor).orElseThrow());
        cursor = calc.nextCursor(cursor, members.size());
        assertEquals(0, cursor);
        assertEquals("Nandan", calc.pickMemberAtCursor(members, cursor).orElseThrow());
    }

    @Test
    void singleMemberAndEmptyRotationAreSafe() {
        assertEquals("Solo", calc.pickMemberAtCursor(List.of("Solo"), 0).orElseThrow());
        assertEquals(0, calc.nextCursor(0, 1));
        assertTrue(calc.pickMemberAtCursor(List.of(), 0).isEmpty());
        assertEquals(0, calc.nextCursor(0, 0));
    }

    @Test
    void monthlyScheduleOn31stClampsFebruaryAndPreserves31ForMarch() {
        Instant jan31 = calc.computeFirstOccurrence(
                RecurrenceType.MONTHLY, 1, null, List.of(), 31,
                LocalDate.of(2027, 1, 1), LocalTime.of(20, 0), "Asia/Kolkata"
        );
        assertEquals(LocalDate.of(2027, 1, 31), jan31.atZone(ist).toLocalDate());

        Instant feb28 = calc.computeNextOccurrence(
                jan31, RecurrenceType.MONTHLY, 1, null, List.of(), 31,
                LocalTime.of(20, 0), "Asia/Kolkata"
        );
        assertEquals(LocalDate.of(2027, 2, 28), feb28.atZone(ist).toLocalDate());

        Instant mar31 = calc.computeNextOccurrence(
                feb28, RecurrenceType.MONTHLY, 1, null, List.of(), 31,
                LocalTime.of(20, 0), "Asia/Kolkata"
        );
        assertEquals(LocalDate.of(2027, 3, 31), mar31.atZone(ist).toLocalDate());
    }

    @Test
    void monthlyScheduleOn31stHandlesLeapYearFebruary29() {
        Instant jan31 = calc.computeFirstOccurrence(
                RecurrenceType.MONTHLY, 1, null, List.of(), 31,
                LocalDate.of(2028, 1, 31), LocalTime.of(19, 30), "Asia/Kolkata"
        );
        Instant feb29 = calc.computeNextOccurrence(
                jan31, RecurrenceType.MONTHLY, 1, null, List.of(), 31,
                LocalTime.of(19, 30), "Asia/Kolkata"
        );
        assertEquals(LocalDate.of(2028, 2, 29), feb29.atZone(ist).toLocalDate());
        assertEquals(LocalTime.of(19, 30), feb29.atZone(ist).toLocalTime());
    }

    @Test
    void weeklyAndCustomRecurrenceAdvanceAccurately() {
        // Mon 2027-01-04 -> Wed 2027-01-06 -> Mon 2027-01-11
        Instant mon = calc.computeFirstOccurrence(
                RecurrenceType.WEEKLY, 1, null, List.of(1, 3), null,
                LocalDate.of(2027, 1, 4), LocalTime.of(9, 0), "Asia/Kolkata"
        );
        assertEquals(LocalDate.of(2027, 1, 4), mon.atZone(ist).toLocalDate());

        Instant wed = calc.computeNextOccurrence(
                mon, RecurrenceType.WEEKLY, 1, null, List.of(1, 3), null,
                LocalTime.of(9, 0), "Asia/Kolkata"
        );
        assertEquals(LocalDate.of(2027, 1, 6), wed.atZone(ist).toLocalDate());

        Instant nextMon = calc.computeNextOccurrence(
                wed, RecurrenceType.WEEKLY, 1, null, List.of(1, 3), null,
                LocalTime.of(9, 0), "Asia/Kolkata"
        );
        assertEquals(LocalDate.of(2027, 1, 11), nextMon.atZone(ist).toLocalDate());

        Instant custom = calc.computeNextOccurrence(
                mon, RecurrenceType.CUSTOM, 3, RecurrenceUnit.DAYS, List.of(), null,
                LocalTime.of(9, 0), "Asia/Kolkata"
        );
        assertEquals(LocalDate.of(2027, 1, 7), custom.atZone(ist).toLocalDate());
    }
}
