package com.frameflags.unstablesmppractice.primebot.combat;

import com.frameflags.unstablesmppractice.primebot.decision.UtilityCurve;

public final class MeleeRhythmSolver {

    private MeleeRhythmSolver() {}

    public static MeleePlan solve(MeleeFacts facts, WTapLatch latch) {
        return solve(facts, latch, false, false);
    }

    public static MeleePlan solve(MeleeFacts facts, WTapLatch latch,
                                  boolean shieldRaised, boolean guardWindow) {
        return solve(facts, latch, shieldRaised, guardWindow, MeleeCadence.DEFAULT);
    }

    public static MeleePlan solve(MeleeFacts facts, WTapLatch latch,
                                  boolean shieldRaised, boolean guardWindow,
                                  MeleeCadence cadence) {
        if (cadence == null) {
            throw new IllegalArgumentException("cadence must not be null");
        }
        if (!facts.targetValid() || !facts.hasWeapon()) {
            latch.reset();
            return MeleePlan.IDLE;
        }

        float forward = forwardInput(facts.distance());
        boolean sprintAllowed = latch.update(facts.charge(), facts.distance());

        boolean aimOk = facts.facingDot() >= MeleeRhythm.FACING_DOT;
        boolean inRange = facts.distance() <= MeleeRhythm.ATTACK_RANGE;
        boolean armable = aimOk && inRange && facts.targetVulnerable();
        boolean critWindow = !facts.onGround()
            && facts.falling()
            && facts.charge() >= cadence.attackAt();
        boolean comboWindow = facts.onGround() && facts.charge() >= cadence.fullCharge();
        boolean breakWindow = guardWindow
            && facts.charge() >= cadence.guardSwingAt()
            && aimOk
            && inRange
            && facts.targetVulnerable();
        boolean attack = facts.targetVisible()
            && !shieldRaised
            && !facts.friendlyInCone()
            && ((armable && (critWindow || comboWindow)) || breakWindow);

        boolean sprint = (sprintAllowed || (attack && comboWindow))
            && forward > 1.0e-4f && !shieldRaised && !guardWindow;

        boolean jump = !attack
            && !shieldRaised
            && !guardWindow
            && !facts.friendlyInCone()
            && facts.targetVulnerable()
            && facts.onGround()
            && facts.jumpCooldownTicks() <= 0
            && facts.charge() >= cadence.jumpCharge()
            && facts.distance() <= MeleeRhythm.JUMP_RANGE
            && facts.facingDot() >= MeleeRhythm.JUMP_FACING_DOT;

        boolean critExpected = attack && critWindow && !sprint;
        boolean friendlySuppressed = !attack
            && facts.friendlyInCone()
            && armable
            && (critWindow || comboWindow);

        return new MeleePlan(forward, sprint, jump, attack, critExpected, friendlySuppressed);
    }

    static float forwardInput(double distance) {
        if (distance < MeleeRhythm.FACEHUG_DISTANCE) return MeleeRhythm.BACKOFF_INPUT;
        double span = MeleeRhythm.LEASH_DISTANCE - MeleeRhythm.APPROACH_DISTANCE;
        double ratio = (distance - MeleeRhythm.APPROACH_DISTANCE) / span;
        return (float) UtilityCurve.clamp01(ratio);
    }
}
