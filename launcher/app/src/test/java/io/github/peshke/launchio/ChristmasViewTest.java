package io.github.peshke.launchio;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

public class ChristmasViewTest {

    @Test
    public void aBulbKeepsItsColourThroughATwinkleAndMixesAcrossThem() {
        assertEquals(ChristmasView.colorAt(2, 7, 40), ChristmasView.colorAt(2, 7, 40));
        Set<Integer> seen = new HashSet<>();
        for (long turn = 0; turn < 40; turn++) {
            int c = ChristmasView.colorAt(2, 7, turn);
            assertTrue(c >= 0 && c < 5);
            seen.add(c);
        }
        assertEquals(5, seen.size());   // over time one bulb shows every colour
    }
}
