package com.itmecasey.arcbases;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DoorStateLogicTest {
    @Test
    void unpoweredDoorStaysLockedClosed() {
        var d = DoorStateLogic.evaluate(false, DoorMode.PROXIMITY, false, false, true);
        assertFalse(d.shouldOpen());
        assertEquals(DoorStateLogic.StatusColor.RED, d.statusColor());
    }

    @Test
    void unpoweredDoorAllowsManualOrRedstoneOverride() {
        var manual = DoorStateLogic.evaluate(false, DoorMode.LOCKED, false, true, false);
        assertTrue(manual.shouldOpen());
        assertEquals(DoorStateLogic.StatusColor.AMBER, manual.statusColor());

        var rs = DoorStateLogic.evaluate(false, DoorMode.PROXIMITY, true, false, false);
        assertTrue(rs.shouldOpen());
        assertEquals(DoorStateLogic.StatusColor.AMBER, rs.statusColor());
    }

    @Test
    void poweredProximityOpensForAllowedPlayer() {
        var closed = DoorStateLogic.evaluate(true, DoorMode.PROXIMITY, false, false, false);
        assertFalse(closed.shouldOpen());
        assertEquals(DoorStateLogic.StatusColor.CYAN, closed.statusColor());

        var open = DoorStateLogic.evaluate(true, DoorMode.PROXIMITY, false, false, true);
        assertTrue(open.shouldOpen());
        assertEquals(DoorStateLogic.StatusColor.GREEN, open.statusColor());
    }

    @Test
    void poweredLockedIgnoresProximity() {
        var d = DoorStateLogic.evaluate(true, DoorMode.LOCKED, false, false, true);
        assertFalse(d.shouldOpen());
        assertEquals(DoorStateLogic.StatusColor.RED, d.statusColor());
    }

    @Test
    void progressStepsClampBetweenZeroAndOne() {
        assertEquals(0.14F, DoorStateLogic.stepProgress(0.0F, true, 0.14F), 1e-5F);
        assertEquals(1.0F, DoorStateLogic.stepProgress(0.95F, true, 0.14F), 1e-5F);
        assertEquals(0.0F, DoorStateLogic.stepProgress(0.05F, false, 0.14F), 1e-5F);
    }

    @Test
    void doorModeCyclesInOrder() {
        assertEquals(DoorMode.REDSTONE, DoorMode.PROXIMITY.next());
        assertEquals(DoorMode.LOCKED, DoorMode.REDSTONE.next());
        assertEquals(DoorMode.PROXIMITY, DoorMode.LOCKED.next());
    }
}
