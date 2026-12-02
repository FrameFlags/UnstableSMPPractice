package com.frameflags.unstablesmppractice.primebot.combat;

public final class WTapLatch {

    private boolean suppressed;

    public boolean update(float charge, double distance) {
        if (charge < MeleeRhythm.LATCH_RESET_BELOW) {
            suppressed = false;
        } else if (charge >= MeleeRhythm.STOP_SPRINT_AT && distance <= MeleeRhythm.WTAP_RANGE) {
            suppressed = true;
        }
        return !suppressed;
    }

    public void onAttack() {
        suppressed = false;
    }

    public boolean isSuppressed() {
        return suppressed;
    }

    public void reset() {
        suppressed = false;
    }
}
