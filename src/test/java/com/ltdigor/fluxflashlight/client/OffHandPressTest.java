package com.ltdigor.fluxflashlight.client;

import com.ltdigor.fluxflashlight.LampControl;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OffHandPressTest {
    @Test void anEmptyRightHandLetsTheGameUseTheWorldFirst() {
        var off = LampControl.Mount.OFF_HAND;
        assertFalse(OffHandPress.takesClick(off, LampControl.Action.HAND_USE, true));
        // A server without the off-hand message, or a separate flashlight button, keeps the direct toggle.
        assertTrue(OffHandPress.takesClick(off, LampControl.Action.HAND_USE, false));
        assertTrue(OffHandPress.takesClick(off, LampControl.Action.HAND_KEY, true));
        assertTrue(OffHandPress.takesClick(LampControl.Mount.MAIN_HAND, LampControl.Action.HAND_USE, true));
        assertTrue(OffHandPress.takesClick(LampControl.Mount.HEAD, LampControl.Action.HEADLAMP, true));
        assertFalse(OffHandPress.takesClick(null, LampControl.Action.HAND_USE, true));
    }

    @Test void aRightHandLampAlwaysTakesTheClick() {
        // The block in front is never asked: a chest or door stays shut and the lamp switches.
        for (boolean offHandUse : new boolean[]{false, true}) {
            assertTrue(OffHandPress.takesClick(LampControl.Mount.MAIN_HAND, LampControl.Action.HAND_USE, offHandUse));
        }
    }

    private final OffHandPress press = new OffHandPress();

    @Test void oneClickGivesOneToggle() {
        press.pressed();
        press.useStarted();
        assertTrue(press.claim());
        assertFalse(press.claim());
    }

    @Test void holdingNeverTogglesAgain() {
        press.pressed();
        press.useStarted();
        assertTrue(press.claim());
        for (int repeat = 0; repeat < 10; repeat++) {
            press.useStarted();
            assertFalse(press.claim(), "repeat " + repeat);
        }
    }

    @Test void aPressSpentOnTheRightHandCannotToggleLater() {
        press.pressed();
        press.useStarted(); // the right hand placed a block, so nobody claims
        press.useStarted(); // still held, now looking at the sky
        assertFalse(press.claim());
    }

    @Test void theNextClickWorksAgain() {
        press.pressed();
        press.useStarted();
        press.pressed();
        press.useStarted();
        assertTrue(press.claim());
    }

    @Test void aUseWithoutAPressDoesNothing() {
        press.useStarted();
        assertFalse(press.claim());
    }
}
