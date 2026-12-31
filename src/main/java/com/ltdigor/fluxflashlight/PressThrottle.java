package com.ltdigor.fluxflashlight;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/** A modified client must not turn one key into a stream of sounds and broadcasts. */
final class PressThrottle<P> {
    static final int COOLDOWN_TICKS = 2;
    private final Map<P, Map<LampControl.Action, Long>> last = new WeakHashMap<>();

    boolean accept(P player, LampControl.Action action, long tick) {
        Map<LampControl.Action, Long> presses = last.computeIfAbsent(player, ignored -> new HashMap<>());
        Long previous = presses.get(action);
        // A smaller tick means a new server: the old stamp no longer counts.
        if (previous != null && tick >= previous && tick - previous < COOLDOWN_TICKS) return false;
        presses.put(action, tick);
        return true;
    }
}
