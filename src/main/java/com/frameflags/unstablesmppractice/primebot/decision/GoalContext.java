package com.frameflags.unstablesmppractice.primebot.decision;

import java.util.Objects;

public record GoalContext(
    long tick,
    SelfFacts self,
    KitFacts kit,
    ThreatFacts threat,
    TargetFacts target,
    WorldFacts world
) {
    public GoalContext {
        Objects.requireNonNull(self, "self");
        Objects.requireNonNull(kit, "kit");
        Objects.requireNonNull(threat, "threat");
        Objects.requireNonNull(world, "world");
    }

    public boolean hasTarget() {
        return target != null;
    }

    public double selfHealthFraction() {
        return self.healthFraction();
    }

    public record SelfFacts(
        float health,
        float maxHealth,
        int foodLevel,
        boolean onGround,
        boolean gliding,
        boolean inLava,
        boolean onFire,
        boolean inWater,
        double fallDistance,
        double verticalVelocity
    ) {
        public float healthFraction() {
            if (maxHealth <= 0.0f) return 0.0f;
            float f = health / maxHealth;
            return f < 0.0f ? 0.0f : (f > 1.0f ? 1.0f : f);
        }
    }

    public record KitFacts(
        boolean hasMeleeWeapon,
        double meleeAttackDamage,
        int meleeCooldownTicks,
        boolean hasShieldBreak,
        boolean hasShield,
        boolean hasSmashWeapon,
        boolean hasRangedWeapon,
        boolean hasPropulsion,
        boolean hasTeleport,
        boolean hasClutch,
        boolean hasExplosive,
        boolean hasHealItem,
        int healItemCount,
        boolean hasBuffItem,
        boolean hasElytra,
        boolean hasFirework,
        boolean hasAreaDenial,
        boolean hasRangedAmmo,
        boolean hasDeathProtection
    ) {
        public KitFacts(boolean hasMeleeWeapon, double meleeAttackDamage, int meleeCooldownTicks,
                        boolean hasShieldBreak, boolean hasShield, boolean hasSmashWeapon,
                        boolean hasRangedWeapon, boolean hasPropulsion, boolean hasTeleport,
                        boolean hasClutch, boolean hasExplosive, boolean hasHealItem,
                        int healItemCount, boolean hasBuffItem, boolean hasElytra,
                        boolean hasFirework, boolean hasAreaDenial, boolean hasRangedAmmo) {
            this(hasMeleeWeapon, meleeAttackDamage, meleeCooldownTicks, hasShieldBreak,
                hasShield, hasSmashWeapon, hasRangedWeapon, hasPropulsion, hasTeleport,
                hasClutch, hasExplosive, hasHealItem, healItemCount, hasBuffItem,
                hasElytra, hasFirework, hasAreaDenial, hasRangedAmmo, false);
        }

        public KitFacts(boolean hasMeleeWeapon, double meleeAttackDamage, int meleeCooldownTicks,
                        boolean hasShieldBreak, boolean hasShield, boolean hasSmashWeapon,
                        boolean hasRangedWeapon, boolean hasPropulsion, boolean hasTeleport,
                        boolean hasClutch, boolean hasExplosive, boolean hasHealItem,
                        int healItemCount, boolean hasBuffItem, boolean hasElytra,
                        boolean hasFirework, boolean hasAreaDenial) {
            this(hasMeleeWeapon, meleeAttackDamage, meleeCooldownTicks, hasShieldBreak,
                hasShield, hasSmashWeapon, hasRangedWeapon, hasPropulsion, hasTeleport,
                hasClutch, hasExplosive, hasHealItem, healItemCount, hasBuffItem,
                hasElytra, hasFirework, hasAreaDenial, false, false);
        }

        public KitFacts(boolean hasMeleeWeapon, double meleeAttackDamage, int meleeCooldownTicks,
                        boolean hasShieldBreak, boolean hasShield, boolean hasSmashWeapon,
                        boolean hasRangedWeapon, boolean hasPropulsion, boolean hasTeleport,
                        boolean hasClutch, boolean hasExplosive, boolean hasHealItem,
                        int healItemCount, boolean hasBuffItem, boolean hasElytra,
                        boolean hasFirework) {
            this(hasMeleeWeapon, meleeAttackDamage, meleeCooldownTicks, hasShieldBreak,
                hasShield, hasSmashWeapon, hasRangedWeapon, hasPropulsion, hasTeleport,
                hasClutch, hasExplosive, hasHealItem, healItemCount, hasBuffItem,
                hasElytra, hasFirework, false, false, false);
        }

        private static final KitFacts NONE = new KitFacts(
            false, 0.0, 0, false, false, false, false, false, false, false, false, false, 0, false,
            false, false, false, false, false);

        public static KitFacts none() {
            return NONE;
        }
    }

    public record ThreatFacts(
        double highestSeverity,
        double projectileSeverity,
        boolean criticalHealth,
        boolean lowHealth,
        int hostileCountWithin16
    ) {
        private static final ThreatFacts NONE = new ThreatFacts(0.0, 0.0, false, false, 0);

        public static ThreatFacts none() {
            return NONE;
        }
    }

    public record TargetFacts(
        double distance,
        float health,
        float maxHealth,
        boolean visible,
        boolean blocking,
        boolean sneaking,
        boolean sprinting,
        double verticalDelta,
        double closingVelocity,
        int armorValue,
        String username,
        boolean usingItem
    ) {
        public TargetFacts {
            username = username == null ? "Unknown" : username;
        }

        public float healthFraction() {
            if (maxHealth <= 0.0f) return 0.0f;
            float f = health / maxHealth;
            return f < 0.0f ? 0.0f : (f > 1.0f ? 1.0f : f);
        }
    }

    public record WorldFacts(
        boolean hazardousGround,
        double dropDistance,
        boolean underCeiling,
        int nearbyItemEntities
    ) {
        private static final WorldFacts NONE = new WorldFacts(false, 0.0, false, 0);

        public static WorldFacts none() {
            return NONE;
        }
    }
}
