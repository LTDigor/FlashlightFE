package com.ltdigor.fluxflashlight.client;

/**
 * Ties the off-hand toggle to one physical press. Vanilla repeats "use" every few ticks while the
 * button is held, so only the first use of a press may claim it.
 */
final class OffHandPress {
    private boolean fresh;
    private boolean claimable;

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
