package com.frameflags.unstablesmppractice.primebot.combat;

public final class MeleeRhythm {

    private MeleeRhythm() {}

    // ── Swing timing ────────────────────────────────────────────────────

    public static final float ATTACK_AT = 0.95f;
    public static final float FULL_CHARGE = 1.0f;
    public static final float CRIT_MIN_CHARGE = 0.92f;
    public static final float STOP_SPRINT_AT = 0.85f;
    public static final float LATCH_RESET_BELOW = 0.15f;
    public static final int REGEN_WINDOW_TICKS = 10;
    public static final float GUARD_SWING_AT = 0.60f;

    public static final double ATTACK_RANGE = 2.8;
    public static final double WTAP_RANGE = 3.0;
    public static final double JUMP_RANGE = ATTACK_RANGE;
    public static final double CRIT_ZONE_MAX = 2.0;
    public static final double APPROACH_DISTANCE = 1.94;
    public static final double LEASH_DISTANCE = 2.79;
    public static final double FACEHUG_DISTANCE = 1.1;
    public static final float BACKOFF_INPUT = -0.5f;

    public static final double FACING_DOT = 0.7;
    public static final double JUMP_FACING_DOT = 0.7;
    public static final int JUMP_COOLDOWN_TICKS = 15;
    public static final float JUMP_CHARGE = 0.85f;

    public static final double FRIENDLY_CONE_RANGE = 3.0;
    public static final double FRIENDLY_CONE_DOT = 0.5;
}
