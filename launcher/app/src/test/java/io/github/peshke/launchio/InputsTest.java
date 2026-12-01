package io.github.peshke.launchio;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class InputsTest {

    private static final String PORT = "com.tcl.tvinput/.TvPassThroughService/HW16";
    private static final String DEVICE = "com.tcl.tvinput/.TvPassThroughService/HDMI200008";

    @Test
    public void aDeviceIsChosenByItsPortOrItsOwnId() {
        Inputs.Input device = new Inputs.Input(DEVICE, PORT, "Apple TV · HDMI 2", "Apple TV", true, -1);
        assertTrue(device.chosenIn(Arrays.asList(PORT)));
        assertTrue(device.chosenIn(Arrays.asList(DEVICE)));
        Inputs.Input bare = new Inputs.Input(PORT, "HDMI 2", "HDMI 2", true, -1);
        assertTrue(bare.chosenIn(Arrays.asList(PORT)));   // the device is asleep: its port keeps the tile
        assertFalse(bare.chosenIn(Arrays.asList(DEVICE)));
    }

    @Test
    public void savedDeviceIdsBecomePorts() {
        List<Inputs.Input> now = Arrays.asList(
                new Inputs.Input(DEVICE, PORT, "Apple TV · HDMI 2", "Apple TV", true, -1),
                new Inputs.Input("x/HW15", "HDMI 1", "HDMI 1", true, -1));
        assertEquals(Arrays.asList(PORT, "x/HW15"), Inputs.savedAsPorts(Arrays.asList(DEVICE, "x/HW15"), now));
        // The device is off: nothing to learn its port from, so the id stays as it was.
        assertEquals(Arrays.asList(DEVICE), Inputs.savedAsPorts(Arrays.asList(DEVICE), Arrays.asList()));
    }
}
