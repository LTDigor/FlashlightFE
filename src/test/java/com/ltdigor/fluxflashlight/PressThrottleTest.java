package com.ltdigor.fluxflashlight;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PressThrottleTest {
    private final PressThrottle<String> throttle = new PressThrottle<>();

    @Test void repeatsWithinTheCooldownAreDropped() {
        assertTrue(throttle.accept("a", LampControl.Action.HAND_KEY, 100));
        assertFalse(throttle.accept("a", LampControl.Action.HAND_KEY, 100));
        assertFalse(throttle.accept("a", LampControl.Action.HAND_KEY, 101));
        assertTrue(throttle.accept("a", LampControl.Action.HAND_KEY, 102));
    }

    @Test void otherPlayersAndOtherLampsAreIndependent() {
        assertTrue(throttle.accept("a", LampControl.Action.HAND_KEY, 100));
        assertTrue(throttle.accept("a", LampControl.Action.HEADLAMP, 100));
        assertTrue(throttle.accept("b", LampControl.Action.HAND_KEY, 100));
    }

    @Test void restartedTickCounterDoesNotBlock() {
        assertTrue(throttle.accept("a", LampControl.Action.HAND_KEY, 5000));
        assertTrue(throttle.accept("a", LampControl.Action.HAND_KEY, 3));
    }
}
