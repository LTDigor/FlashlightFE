package com.ltdigor.fluxflashlight.client;

import com.ltdigor.fluxflashlight.LampControl;

/**
 * Ties the off-hand toggle to one physical press. Vanilla repeats "use" every few ticks while the
 * button is held, so only the first use of a press may claim it.
 */
final class OffHandPress {
    private boolean fresh;
    private boolean claimable;

    /**
     * Whether a flashlight button press goes straight to the lamp instead of the game. An off-hand
     * lamp on the use button waits for the block and the entity first.
     */
    static boolean takesClick(LampControl.Mount target, LampControl.Action action, boolean offHandUse) {
        return target != null && !(offHandUse && action == LampControl.Action.HAND_USE
            && target == LampControl.Mount.OFF_HAND);
    }

    void pressed() { fresh = true; }

    /** Vanilla starts one round of hand use. */
    void useStarted() {
        claimable = fresh;
        fresh = false;
    }

    boolean claim() {
        boolean result = claimable;
        claimable = false;
        return result;
    }
}
