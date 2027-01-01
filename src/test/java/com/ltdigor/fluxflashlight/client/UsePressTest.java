package com.ltdigor.fluxflashlight.client;

import com.ltdigor.fluxflashlight.LampControl;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class UsePressTest {
    private static final LampControl.Mount MAIN = LampControl.Mount.MAIN_HAND;
    private static final LampControl.Mount OFF = LampControl.Mount.OFF_HAND;

    @Test void aLampOnTheUseButtonWaitsForTheWorld() {
        assertFalse(UsePress.takesClick(MAIN, LampControl.Action.HAND_USE, true, true));
        assertFalse(UsePress.takesClick(OFF, LampControl.Action.HAND_USE, true, true));
    }

    @Test void aMainHandLampNeedsNoNewServerMessage() {
        assertFalse(UsePress.takesClick(MAIN, LampControl.Action.HAND_USE, true, false));
        // An older server cannot be told about the off hand, so that toggle stays direct.
        assertTrue(UsePress.takesClick(OFF, LampControl.Action.HAND_USE, true, false));
    }

    @Test void separateKeysAndTheHeadlampKeepTheDirectToggle() {
        assertTrue(UsePress.takesClick(MAIN, LampControl.Action.HAND_USE, false, true));
        assertTrue(UsePress.takesClick(OFF, LampControl.Action.HAND_USE, false, true));
        assertTrue(UsePress.takesClick(MAIN, LampControl.Action.HAND_KEY, true, true));
        assertTrue(UsePress.takesClick(OFF, LampControl.Action.HAND_KEY, true, true));
        assertTrue(UsePress.takesClick(LampControl.Mount.HEAD, LampControl.Action.HEADLAMP, true, true));
        assertFalse(UsePress.takesClick(null, LampControl.Action.HAND_USE, true, true));
    }

    @Test void afterAMainHandToggleTheLeftHandStaysIdleForThatPress() {
        press.pressed();
        press.useStarted();
        assertFalse(press.spentByMainHand(), "nothing toggled yet");
        assertTrue(press.claimForMainHand());
        assertTrue(press.spentByMainHand());
        for (int repeat = 0; repeat < 10; repeat++) {
            press.useStarted();
            assertFalse(press.claimForMainHand(), "repeat " + repeat);
            assertTrue(press.spentByMainHand(), "repeat " + repeat);
        }
        press.pressed();
        assertFalse(press.spentByMainHand(), "the next press is free again");
    }

    @Test void aPressTheWorldTookDoesNotIdleTheLeftHand() {
        press.pressed();
        press.useStarted(); // a chest opened, so the lamp never got its turn
        press.useStarted();
        assertFalse(press.claimForMainHand());
        assertFalse(press.spentByMainHand());
    }

    private final UsePress press = new UsePress();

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
