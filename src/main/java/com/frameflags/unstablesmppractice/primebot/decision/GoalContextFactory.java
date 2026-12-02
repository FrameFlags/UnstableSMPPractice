package com.frameflags.unstablesmppractice.primebot.decision;

import com.frameflags.unstablesmppractice.primebot.capability.InventorySnapshot;
import com.frameflags.unstablesmppractice.primebot.capability.ItemCapability;
import com.frameflags.unstablesmppractice.primebot.capability.ItemDescriptor;
import com.frameflags.unstablesmppractice.primebot.perception.observation.EntityObservation;
import com.frameflags.unstablesmppractice.primebot.perception.observation.EnvironmentObservation;
import com.frameflags.unstablesmppractice.primebot.perception.observation.PlayerObservation;
import com.frameflags.unstablesmppractice.primebot.perception.observation.ProjectileObservation;
import com.frameflags.unstablesmppractice.primebot.perception.observation.SelfObservation;
import com.frameflags.unstablesmppractice.primebot.perception.observation.ThreatObservation;
import com.frameflags.unstablesmppractice.primebot.perception.observation.WorldState;
import com.frameflags.unstablesmppractice.primebot.perception.spatial.VisibilityStatus;

import java.util.ArrayList;
import java.util.List;
import java.util.Comparator;

public final class GoalContextFactory {

    public static final String DROPPED_ITEM_TYPE = "item";
    public static final double OCCLUDED_SELECTION_MAX_DISTANCE = 8.0;
    public static final double HOSTILE_SCAN_RADIUS = 16.0;
    public static final double LOOT_SCAN_RADIUS = 12.0;

    private GoalContextFactory() {}

    public static GoalContext from(long tick,
                                   WorldState state,
                                   InventorySnapshot inventory,
                                   String selfTeamName) {
        return new GoalContext(
            tick,
            selfFacts(state),
            kitFacts(inventory),
            threatFacts(state, selfTeamName),
            targetFacts(state, selfTeamName),
            worldFacts(state));
    }

    // ── Self ────────────────────────────────────────────────────────────

    static GoalContext.SelfFacts selfFacts(WorldState state) {
        SelfObservation self = state.self();
        return new GoalContext.SelfFacts(
            self.health(),
            self.maxHealth(),
            self.foodLevel(),
            self.onGround(),
            self.gliding(),
            self.inLava(),
            self.onFire(),
            self.submergedInWater(),
            self.fallDistance(),
            self.velocity() == null ? 0.0 : self.velocity().y);
    }

    // ── Kit ─────────────────────────────────────────────────────────────

    static GoalContext.KitFacts kitFacts(InventorySnapshot inventory) {
        if (inventory == null) return GoalContext.KitFacts.none();

        var capabilities = inventory.capabilities();
        ItemDescriptor melee = bestMeleeWeapon(inventory);

        int healStacks = 0;
        for (ItemDescriptor descriptor : allDescriptors(inventory)) {
            if (descriptor.capabilities().contains(ItemCapability.CONSUME_HEAL)) {
                healStacks += Math.max(1, descriptor.count());
            }
        }

        return new GoalContext.KitFacts(
            melee != null,
            melee == null ? 0.0 : melee.attackDamage(),
            melee == null ? 0 : melee.cooldownTicks(),
            capabilities.contains(ItemCapability.SHIELD_BREAK),
            capabilities.contains(ItemCapability.DEFENSE_BLOCK),
            capabilities.contains(ItemCapability.SMASH_ATTACK),
            capabilities.contains(ItemCapability.RANGED_PROJECTILE),
            capabilities.contains(ItemCapability.MOBILITY_PROPEL),
            capabilities.contains(ItemCapability.MOBILITY_TELEPORT),
            capabilities.contains(ItemCapability.TERRAIN_CLUTCH),
            capabilities.contains(ItemCapability.EXPLOSIVE_HAZARD),
            capabilities.contains(ItemCapability.CONSUME_HEAL),
            healStacks,
            capabilities.contains(ItemCapability.CONSUME_BUFF),
            capabilities.contains(ItemCapability.GLIDE),
            capabilities.contains(ItemCapability.AERIAL_BOOST),
            capabilities.contains(ItemCapability.AREA_DENIAL),
            capabilities.contains(ItemCapability.RANGED_AMMO),
            inventory.offhand().capabilities().contains(ItemCapability.DEATH_PROTECTION));
    }

    private static ItemDescriptor bestMeleeWeapon(InventorySnapshot inventory) {
        ItemDescriptor best = null;
        for (ItemDescriptor descriptor : allDescriptors(inventory)) {
            if (!descriptor.capabilities().contains(ItemCapability.MELEE_STRIKE)) continue;
            if (best == null || descriptor.attackDamage() > best.attackDamage()) {
                best = descriptor;
            }
        }
        return best;
    }

    private static List<ItemDescriptor> allDescriptors(InventorySnapshot inventory) {
        List<ItemDescriptor> all = new ArrayList<>(inventory.mainInventory().size() + 2);
        all.addAll(inventory.mainInventory());
        all.addAll(inventory.armor().values());
        all.add(inventory.offhand());
        return all;
    }

    // ── Threat ──────────────────────────────────────────────────────────

    static GoalContext.ThreatFacts threatFacts(WorldState state, String selfTeamName) {
        double highest = 0.0;
        for (ThreatObservation threat : state.threats()) {
            if (threat.severity() > highest) highest = threat.severity();
        }

        double projectile = 0.0;
        for (ProjectileObservation p : state.projectiles()) {
            if (p.incomingTowardsBot() && p.threatSeverity() > projectile) {
                projectile = p.threatSeverity();
            }
        }

        int hostiles = 0;
        double radiusSq = HOSTILE_SCAN_RADIUS * HOSTILE_SCAN_RADIUS;
        for (PlayerObservation player : state.players().values()) {
            if (player.creative()) continue;
            if (!isHostile(player.teamName(), selfTeamName)) continue;
            if (player.squaredDistance() <= radiusSq) hostiles++;
        }

        float health = state.self().health();
        return new GoalContext.ThreatFacts(
            UtilityCurve.clamp01(highest),
            UtilityCurve.clamp01(projectile),
            health <= 4.0f,
            health <= 10.0f,
            hostiles);
    }

    // ── Target ──────────────────────────────────────────────────────────

    public static PlayerObservation selectHostileTarget(WorldState state, String selfTeamName) {
        PlayerObservation forced = forcedTarget(state);
        if (forced != null) return forced;

        PlayerObservation bestVisible = null;
        PlayerObservation bestUnseen = null;

        for (PlayerObservation player : state.players().values()) {
            EntityObservation base = player.base();
            if (!base.alive() || player.creative()) continue;
            if (!isHostile(player.teamName(), selfTeamName)) continue;

            if (player.isVisible()) {
                if (closerThan(player, bestVisible)) {
                    bestVisible = player;
                }
            } else if (player.distance() <= unseenLimit(player)) {
                if (closerThan(player, bestUnseen)) {
                    bestUnseen = player;
                }
            }
        }

        return bestVisible != null ? bestVisible : bestUnseen;
    }

    private static PlayerObservation forcedTarget(WorldState state) {
        String name = state.self().focusTargetName();
        if (name == null || name.isEmpty()) return null;

        for (PlayerObservation player : state.players().values()) {
            if (!name.equals(player.username())) continue;
            if (!player.base().alive()) return null;
            return player;
        }
        return null;
    }

    private static double unseenLimit(PlayerObservation player) {
        return player.base().visibility() == VisibilityStatus.OUT_OF_RANGE
            ? Double.POSITIVE_INFINITY
            : OCCLUDED_SELECTION_MAX_DISTANCE;
    }

    private static boolean closerThan(PlayerObservation candidate, PlayerObservation current) {
        if (current == null) return true;
        if (candidate.distance() != current.distance()) {
            return candidate.distance() < current.distance();
        }
        return candidate.entityId() < current.entityId();
    }

    static GoalContext.TargetFacts targetFacts(WorldState state, String selfTeamName) {
        PlayerObservation chosen = selectHostileTarget(state, selfTeamName);
        if (chosen == null) return null;

        EntityObservation base = chosen.base();
        return new GoalContext.TargetFacts(
            chosen.distance(),
            chosen.health(),
            chosen.maxHealth(),
            chosen.isVisible(),
            chosen.blocking(),
            chosen.sneaking(),
            chosen.sprinting(),
            base.pos().y - state.self().pos().y,
            base.closingVelocity(),
            chosen.armorValue(),
            chosen.username(),
            chosen.usingItem());
    }

    public static boolean isHostile(String otherTeam, String selfTeam) {
        String other = otherTeam == null ? "" : otherTeam;
        if (other.isEmpty()) return true;
        String mine = selfTeam == null ? "" : selfTeam;
        return !other.equals(mine);
    }

    // ── World ───────────────────────────────────────────────────────────

    static GoalContext.WorldFacts worldFacts(WorldState state) {
        EnvironmentObservation env = state.environment();

        int items = 0;
        double radiusSq = LOOT_SCAN_RADIUS * LOOT_SCAN_RADIUS;
        for (EntityObservation entity : state.entities().values()) {
            if (!isDroppedItem(entity.entityType())) continue;
            if (entity.squaredDistance() <= radiusSq) items++;
        }

        return new GoalContext.WorldFacts(
            env.isHazardousGround(),
            env.dropDistance(),
            env.underCeiling(),
            items);
    }

    public static boolean isDroppedItem(String entityType) {
        if (entityType == null) return false;
        return DROPPED_ITEM_TYPE.equals(entityType)
            || "minecraft:item".equals(entityType)
            || "entity.minecraft.item".equals(entityType);
    }
}
