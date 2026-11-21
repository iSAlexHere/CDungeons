package net.celestialmc.dungeons.util;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pure-logic tests that need no server: formulas, number formatting, durations, locations. */
class UtilTest {

    @Test
    void formulaArithmeticAndPrecedence() {
        assertEquals(14, Formula.parse("2 + 3 * 4").eval(), 1e-9);
        assertEquals(20, Formula.parse("(2 + 3) * 4").eval(), 1e-9);
        assertEquals(-8, Formula.parse("-2 ^ 3").eval(), 1e-9);
        assertEquals(512, Formula.parse("2 ^ 3 ^ 2").eval(), 1e-9);
        assertEquals(1, Formula.parse("7 % 3").eval(), 1e-9);
        assertEquals(1500, Formula.parse("1.5e3").eval(), 1e-9);
        assertEquals(0, Formula.parse("5 / 0").eval(), 1e-9, "division by zero must not produce Infinity/NaN");
    }

    @Test
    void formulaVariablesAndFunctions() {
        assertEquals(100 * Math.pow(1.1, 10), Formula.parse("base * growth ^ level").eval("base", 100, "growth", 1.1, "level", 10), 1e-6);
        assertEquals(50, Formula.parse("min(50, 5 + 0.25 * level)").eval("level", 400), 1e-9);
        assertEquals(3, Formula.parse("1 + floor(level / 50)").eval("level", 120), 1e-9);
        assertEquals(8, Formula.parse("max(pow(2, 3), sqrt(16))").eval(), 1e-9);
        assertEquals(0, Formula.parse("unknown_variable * 5").eval(), 1e-9);
    }

    @Test
    void formulaRejectsGarbage() {
        assertThrows(IllegalArgumentException.class, () -> Formula.parse("2 +"));
        assertThrows(IllegalArgumentException.class, () -> Formula.parse("(1 + 2"));
        assertThrows(IllegalArgumentException.class, () -> Formula.parse("nope(3)"));
        assertThrows(IllegalArgumentException.class, () -> Formula.parse("1 2"));
        assertThrows(IllegalArgumentException.class, () -> Formula.parse(""));
    }

    @Test
    void numberFormatting() {
        NumberFormatter.configure(List.of(), 2);
        assertEquals("0", NumberFormatter.format(0));
        assertEquals("999", NumberFormatter.format(999));
        assertEquals("12.5", NumberFormatter.format(12.5));
        assertEquals("1K", NumberFormatter.format(1000));
        assertEquals("1.2K", NumberFormatter.format(1200));
        assertEquals("3.45M", NumberFormatter.format(3_456_789));
        assertEquals("999.99K", NumberFormatter.format(999_999), "must round down, never up to 1000K");
        assertEquals("1M", NumberFormatter.format(1_000_000));
        assertEquals("5B", NumberFormatter.format(5e9));
        assertEquals("1.1T", NumberFormatter.format(1.1e12));
        assertEquals("2Qa", NumberFormatter.format(2e15));
        assertEquals("-1.5K", NumberFormatter.format(-1500));
        assertEquals("1,234,567", NumberFormatter.commas(1234567.8));
        assertTrue(NumberFormatter.format(1e90).contains("e"), "beyond the suffix table falls back to scientific notation");
    }

    @Test
    void numberParsing() {
        NumberFormatter.configure(List.of(), 2);
        assertEquals(1500, NumberFormatter.parse("1.5K"), 1e-9);
        assertEquals(2e6, NumberFormatter.parse("2m"), 1e-9);
        assertEquals(2.5e9, NumberFormatter.parse("2.5B"), 1e-3);
        assertEquals(3e15, NumberFormatter.parse("3Qa"), 1);
        assertEquals(1e36, NumberFormatter.parse("1UDc"), 1e24, "longest suffix wins over 'Dc'");
        assertEquals(1234, NumberFormatter.parse("1,234"), 1e-9);
        assertTrue(Double.isNaN(NumberFormatter.parse("abc")));
        assertTrue(Double.isNaN(NumberFormatter.parse("")));
        assertTrue(Double.isNaN(NumberFormatter.parse("NaN")));
    }

    @Test
    void formatAndParseRoundTripAcrossMagnitudes() {
        NumberFormatter.configure(List.of(), 2);
        for (int exponent = 0; exponent <= 60; exponent++) {
            double value = 1.5 * Math.pow(10, exponent);
            double parsed = NumberFormatter.parse(NumberFormatter.format(value));
            assertEquals(value, parsed, value * 0.01, "round trip failed for 1.5e" + exponent);
        }
    }

    @Test
    void durations() {
        assertEquals(90_000, Text.parseDuration("90"));
        assertEquals(1_800_000, Text.parseDuration("30m"));
        assertEquals(5_400_000, Text.parseDuration("1h30m"));
        assertEquals(172_800_000, Text.parseDuration("2d"));
        assertEquals(-1, Text.parseDuration("soon"));
        assertEquals(-1, Text.parseDuration("10x"));
        assertEquals(-1, Text.parseDuration("0"));
        assertEquals("1h 2m", Text.duration(3_725_000));
        assertEquals("4m 10s", Text.duration(250_000));
        assertEquals("0s", Text.duration(-5));
    }

    @Test
    void locationRefs() {
        LocationRef ref = LocationRef.parse("world, 10.5, 64, -3.25, 90, 0");
        assertEquals("world", ref.world());
        assertEquals(10.5, ref.x(), 1e-9);
        assertEquals(-3.25, ref.z(), 1e-9);
        assertEquals(90f, ref.yaw());
        assertEquals(ref, LocationRef.parse(ref.serialize()));
        assertNull(LocationRef.parse(""));
        assertNull(LocationRef.parse("world,1,2"));
        assertNull(LocationRef.parse("world,a,b,c"));
    }

    @Test
    void textReplace() {
        assertEquals("Hi Steve, level 5", Text.replace("Hi {player}, level {level}", "player", "Steve", "level", "5"));
        assertEquals("{unknown}", Text.replace("{unknown}", "player", "Steve"));
    }
}
