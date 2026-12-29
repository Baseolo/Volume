package it.volumi;

import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class LogicTest {
    @Test public void targets() {
        assertEquals(11, Logic.targetIndex(70, 0, 15));
        assertEquals(5, Logic.targetIndex(70, 0, 7));
        assertEquals(1, Logic.targetIndex(10, 1, 7));
        assertEquals(1, Logic.targetIndex(0, 1, 5));   // le chiamate non arrivano a zero
        assertEquals(15, Logic.targetIndex(100, 0, 15));
    }

    @Test public void matchThresholds() {
        assertEquals(Logic.Match.GREEN, Logic.match(Logic.distance(10, 11, 15)));   // 6,7%
        assertEquals(Logic.Match.GREEN, Logic.match(Logic.distance(9, 10, 10)));    // 10%
        assertEquals(Logic.Match.YELLOW, Logic.match(Logic.distance(9, 11, 15)));   // 13,3%
        assertEquals(Logic.Match.YELLOW, Logic.match(Logic.distance(4, 5, 7)));     // 14,3%
        assertEquals(Logic.Match.YELLOW, Logic.match(Logic.distance(3, 4, 4)));     // 25%
        assertEquals(Logic.Match.RED, Logic.match(Logic.distance(3, 5, 7)));        // 28,6%
    }

    @Test public void savedLevelsSurviveRoundTrip() {
        for (int max = 1; max <= 99; max++)
            for (int level = 0; level <= max; level++)
                assertEquals(level, Logic.targetIndex(Math.round(level * 100f / max), 0, max));
    }
}
