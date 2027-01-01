package com.ltdigor.fluxflashlight.client;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OffHandPressTest {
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
