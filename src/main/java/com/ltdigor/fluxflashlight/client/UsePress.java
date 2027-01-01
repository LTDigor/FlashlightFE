package com.ltdigor.fluxflashlight.client;

import com.ltdigor.fluxflashlight.LampControl;

/**
 * Ties a deferred toggle to one physical press. Vanilla repeats "use" every few ticks while the
 * button is held, so only the first use of a press may claim it.
 */
final class UsePress {
    private boolean fresh;
    private boolean claimable;
    private boolean spentByMainHand;

    /**
     * Whether a flashlight button press goes straight to the lamp instead of the game. A hand lamp
     * on the use button waits for the block and the entity first. The right hand is reported with a
     * message every server version knows; the off hand needs one that older servers lack.
     */
    static boolean takesClick(LampControl.Mount target, LampControl.Action action, boolean sharesUse,
                              boolean offHandMessage) {
        if (target == null) return false;
        if (!sharesUse || action != LampControl.Action.HAND_USE) return true;
        return target == LampControl.Mount.OFF_HAND && !offHandMessage;
    }

    void pressed() {
        fresh = true;
        spentByMainHand = false;
    }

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

    boolean claimForMainHand() {
        boolean result = claim();
        spentByMainHand |= result;
        return result;
    }

    /** The right-hand lamp answered this press, so the left hand stays out of it until the next one. */
    boolean spentByMainHand() { return spentByMainHand; }
}
