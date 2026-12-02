package com.frameflags.unstablesmppractice.primebot.bot;

import com.mojang.authlib.GameProfile;

import com.frameflags.unstablesmppractice.primebot.decision.DecisionEngine;
import com.frameflags.unstablesmppractice.primebot.decision.GoalSelector;
import com.frameflags.unstablesmppractice.primebot.decision.UtilityEngine;
import com.frameflags.unstablesmppractice.primebot.net.PrimeBotConnection;
import com.frameflags.unstablesmppractice.primebot.net.PrimeBotNetworkHandler;
import com.frameflags.unstablesmppractice.primebot.tuning.BotProfile;
import com.frameflags.unstablesmppractice.primebot.tuning.KitApplier;
import com.frameflags.unstablesmppractice.primebot.tuning.KitDefinition;
import com.frameflags.unstablesmppractice.primebot.tuning.TuningRegistry;

import net.minecraft.entity.Entity;
import net.minecraft.network.packet.c2s.common.SyncedClientOptions;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ConnectedClientData;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.block.BlockState;
import net.minecraft.util.Uuids;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;
import net.minecraft.world.WorldProperties;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;
import java.util.UUID;

/**
 * Manages a single PrimeBot player — wraps a vanilla {@link ServerPlayerEntity}
 * with lifecycle tracking and clean creation/removal/respawn semantics.
 */
public final class PrimeBotPlayerEntity {

    private static final Logger LOGGER = LoggerFactory.getLogger("primebot");

    private static final double MAX_PHYSICS_STEP = 8.0;
    private static final int FALL_GRACE_TICKS = 2;

    private final UUID id;
    private final String name;
    private final GameProfile profile;
    private final BotProfile tuningProfile;
    private final KitDefinition kit;
    private final com.frameflags.unstablesmppractice.primebot.actuation.PrimeBotActuator actuator;
    private final com.frameflags.unstablesmppractice.primebot.perception.PerceptionEngine perception;
    private final com.frameflags.unstablesmppractice.primebot.capability.InventorySnapshotCache inventorySnapshots;
    private final com.frameflags.unstablesmppractice.primebot.decision.DecisionEngine decision;
    private final com.frameflags.unstablesmppractice.primebot.combat.MeleeController combat;
    private final com.frameflags.unstablesmppractice.primebot.combat.MaceController mace;
    private final com.frameflags.unstablesmppractice.primebot.combat.PearlController pearl;
    private final com.frameflags.unstablesmppractice.primebot.combat.RangedController ranged;
    private final com.frameflags.unstablesmppractice.primebot.defense.DefenseController defense;
    private final com.frameflags.unstablesmppractice.primebot.navigation.NavigationController navigation;
    private final com.frameflags.unstablesmppractice.primebot.hazard.HazardController hazard;
    private final com.frameflags.unstablesmppractice.primebot.equipment.EquipmentController equipment;
    private final com.frameflags.unstablesmppractice.primebot.loot.LootController loot;

    private volatile ServerPlayerEntity entity;
    private volatile com.frameflags.unstablesmppractice.primebot.net.PrimeBotConnection connection;
    private volatile com.frameflags.unstablesmppractice.primebot.net.PrimeBotNetworkHandler networkHandler;
    private volatile BotLifecycle lifecycle = BotLifecycle.CREATING;
    private long movementPumpTicks;

    private ServerPlayerEntity.Respawn respawnPoint;
    private volatile String focusTargetName = "";
    private double trackedFallDistance;
    private double lastPhysicsY = Double.NaN;
    private int landingGraceTicks;
    private final BotKnockbackQueue knockbackQueue = new BotKnockbackQueue();

    private PrimeBotPlayerEntity(UUID id, String name, GameProfile profile,
                                 BotProfile tuningProfile, KitDefinition kit,
                                 long combatSeed) {
        this.id = Objects.requireNonNull(id);
        this.name = Objects.requireNonNull(name);
        this.profile = Objects.requireNonNull(profile);
        this.tuningProfile = Objects.requireNonNull(tuningProfile, "tuningProfile");
        this.kit = Objects.requireNonNull(kit, "kit");
        this.actuator = new com.frameflags.unstablesmppractice.primebot.actuation.PrimeBotActuator(name);
        this.perception = new com.frameflags.unstablesmppractice.primebot.perception.PerceptionEngine();
        this.inventorySnapshots = com.frameflags.unstablesmppractice.primebot.capability.InventorySnapshotCache.defaults();
        this.decision = new com.frameflags.unstablesmppractice.primebot.decision.DecisionEngine(
                com.frameflags.unstablesmppractice.primebot.decision.UtilityEngine.defaults(), new com.frameflags.unstablesmppractice.primebot.decision.GoalSelector(),
                tuningProfile.playstyle(), combatSeed);
        this.combat = new com.frameflags.unstablesmppractice.primebot.combat.MeleeController(
                tuningProfile.humanization(), combatSeed, tuningProfile.bcAttack());
        this.mace = new com.frameflags.unstablesmppractice.primebot.combat.MaceController(
                tuningProfile.humanization(), combatSeed);
        this.pearl = new com.frameflags.unstablesmppractice.primebot.combat.PearlController();
        this.ranged = new com.frameflags.unstablesmppractice.primebot.combat.RangedController(
                tuningProfile.humanization(), combatSeed);
        this.defense = new com.frameflags.unstablesmppractice.primebot.defense.DefenseController();
        this.navigation = new com.frameflags.unstablesmppractice.primebot.navigation.NavigationController();
        this.hazard = new com.frameflags.unstablesmppractice.primebot.hazard.HazardController();
        this.equipment = new com.frameflags.unstablesmppractice.primebot.equipment.EquipmentController();
        this.loot = new com.frameflags.unstablesmppractice.primebot.loot.LootController();
    }

    public static long seedFor(UUID id) {
        return id.getMostSignificantBits() ^ id.getLeastSignificantBits();
    }

    public static PrimeBotPlayerEntity create(MinecraftServer server,
                                              ServerWorld world,
                                              String name,
                                              Vec3d pos) {
        TuningRegistry registry = TuningRegistry.active();
        BotProfile profile = registry.profile("default").orElseThrow(() ->
                new IllegalStateException("missing built-in profile 'default'"));
        KitDefinition kit = registry.kit("none").orElseThrow(() ->
                new IllegalStateException("missing built-in kit 'none'"));
        return create(server, world, name, pos, profile, kit);
    }

    public static PrimeBotPlayerEntity create(MinecraftServer server,
                                              ServerWorld world,
                                              String name,
                                              Vec3d pos,
                                              BotProfile tuningProfile,
                                              KitDefinition kit) {
        Objects.requireNonNull(name, "name");
        return create(server, world, name, pos, tuningProfile, kit,
                seedFor(Uuids.getOfflinePlayerUuid(name)));
    }

    public static PrimeBotPlayerEntity create(MinecraftServer server,
                                              ServerWorld world,
                                              String name,
                                              Vec3d pos,
                                              BotProfile tuningProfile,
                                              KitDefinition kit,
                                              long combatSeed) {
        Objects.requireNonNull(server, "server");
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(pos, "pos");
        Objects.requireNonNull(tuningProfile, "tuningProfile");
        Objects.requireNonNull(kit, "kit");

        UUID uuid = Uuids.getOfflinePlayerUuid(name);
        GameProfile profile = new GameProfile(uuid, name);
        PrimeBotPlayerEntity bot = new PrimeBotPlayerEntity(
                uuid, name, profile, tuningProfile, kit, combatSeed);

        try {
            bot.initialize(server, world, pos);
            bot.connect(server);
            KitApplier.apply(bot.entity, bot.kit);
            return bot;
        } catch (Exception e) {
            bot.destroyQuietly(server);
            throw new IllegalStateException(
                    "Failed to create PrimeBot '" + name + "'", e);
        }
    }

    private void initialize(MinecraftServer server, ServerWorld world, Vec3d pos) {
        requireState(BotLifecycle.CREATING);

        ServerPlayerEntity player = new ServerPlayerEntity(
                server, world, profile, SyncedClientOptions.createDefault());

        player.setPosition(pos.x, pos.y, pos.z);

        this.respawnPoint = new ServerPlayerEntity.Respawn(
                WorldProperties.SpawnPoint.create(world.getRegistryKey(),
                        BlockPos.ofFloored(pos), player.getYaw(), player.getPitch()),
                true);
        player.setSpawnPoint(respawnPoint, false);

        ConnectedClientData clientData = ConnectedClientData.createDefault(profile, false);
        com.frameflags.unstablesmppractice.primebot.net.PrimeBotNetworkHandler handler = new com.frameflags.unstablesmppractice.primebot.net.PrimeBotNetworkHandler(server, player, clientData);
        player.networkHandler = handler;

        this.entity = player;
        this.networkHandler = handler;
        this.connection = handler.getBotConnection();
        this.actuator.snapTo(player.getYaw(), player.getPitch());
        this.lifecycle = BotLifecycle.INITIALIZED;
    }

    private void connect(MinecraftServer server) {
        requireState(BotLifecycle.INITIALIZED);
        this.lifecycle = BotLifecycle.CONNECTING;

        server.getPlayerManager().onPlayerConnect(
                connection, entity, ConnectedClientData.createDefault(profile, false));

        entity.networkHandler = networkHandler;
        server.getNetworkIo().getConnections().add(connection);

        entity.changeGameMode(GameMode.SURVIVAL);
        entity.setInvulnerable(false);
        entity.getAbilities().invulnerable = false;
        entity.getAbilities().allowFlying = false;
        entity.getAbilities().flying = false;
        entity.sendAbilitiesUpdate();
        entity.timeUntilRegen = 0;
        entity.hurtTime = 0;

        this.lifecycle = BotLifecycle.ACTIVE;
        LOGGER.info("[PrimeBot] '{}' ({}) is now ACTIVE in {} at ({}, {}, {})",
                name, id,
                world().getRegistryKey().getValue(),
                fmt(entity.getX()), fmt(entity.getY()), fmt(entity.getZ()));
    }

    public void disconnect(MinecraftServer server) {
        if (lifecycle.isTerminal()) return;
        this.lifecycle = BotLifecycle.DISCONNECTING;

        try {
            if (entity != null) {
                server.getPlayerManager().remove(entity);
                if (!entity.isRemoved()) {
                    entity.remove(Entity.RemovalReason.DISCARDED);
                }
            }
        } catch (Exception e) {
            LOGGER.error("[PrimeBot] Error removing '{}' from server", name, e);
        }

        try {
            if (connection != null) {
                server.getNetworkIo().getConnections().remove(connection);
            }
        } catch (Exception e) {
            LOGGER.warn("[PrimeBot] Error unregistering connection for '{}'", name, e);
        }

        closeConnection();
        perception.clear();
        inventorySnapshots.clear();
        decision.clear();
        combat.reset();
        mace.reset();
        pearl.reset();
        ranged.reset();
        defense.reset();
        navigation.reset();
        hazard.reset();
        equipment.reset();
        loot.reset(navigation);
        this.lifecycle = BotLifecycle.DESTROYED;
        LOGGER.info("[PrimeBot] '{}' ({}) DESTROYED", name, id);
    }

    public void handleDeath() {
        if (lifecycle == BotLifecycle.ACTIVE) {
            this.lifecycle = BotLifecycle.DEAD;
            LOGGER.info("[PrimeBot] '{}' died", name);
        }
    }

    public PrimeBotPlayerEntity respawn(MinecraftServer server) {
        if (lifecycle != BotLifecycle.DEAD) {
            LOGGER.warn("[PrimeBot] Tried to respawn '{}' in state {}", name, lifecycle);
            return this;
        }

        this.lifecycle = BotLifecycle.RESPAWNING;

        try {
            ServerPlayerEntity oldEntity = this.entity;
            ServerPlayerEntity newEntity = server.getPlayerManager()
                    .respawnPlayer(oldEntity, false, Entity.RemovalReason.KILLED);

            this.entity = newEntity;

            newEntity.networkHandler = this.networkHandler;
            this.networkHandler.player = newEntity;
            this.networkHandler.clearPendingVelocity();

            if (!server.getNetworkIo().getConnections().contains(connection)) {
                server.getNetworkIo().getConnections().add(connection);
            }

            newEntity.setSpawnPoint(this.respawnPoint, false);

            newEntity.setHealth(newEntity.getMaxHealth());
            newEntity.getHungerManager().setFoodLevel(20);

            newEntity.changeGameMode(GameMode.SURVIVAL);
            newEntity.setInvulnerable(false);
            newEntity.getAbilities().invulnerable = false;
            newEntity.getAbilities().allowFlying = false;
            newEntity.getAbilities().flying = false;
            newEntity.sendAbilitiesUpdate();
            newEntity.timeUntilRegen = 0;
            newEntity.hurtTime = 0;

            this.actuator.reset();
            this.actuator.snapTo(newEntity.getYaw(), newEntity.getPitch());

            this.perception.clear();
            this.inventorySnapshots.clear();
            this.decision.clear();
            this.combat.reset();
            this.mace.reset();
            this.pearl.reset();
            this.ranged.reset();
            this.defense.reset();
            this.navigation.reset();
            this.hazard.reset();
            this.equipment.reset();
            this.loot.reset(this.navigation);
            this.trackedFallDistance = 0.0;
            this.lastPhysicsY = Double.NaN;
            this.landingGraceTicks = 0;
            this.knockbackQueue.clear();

            this.lifecycle = BotLifecycle.ACTIVE;
            LOGGER.info("[PrimeBot] '{}' respawned at ({}, {}, {})",
                    name,
                    fmt(newEntity.getX()), fmt(newEntity.getY()), fmt(newEntity.getZ()));
        } catch (Exception e) {
            LOGGER.error("[PrimeBot] Failed to respawn '{}'", name, e);
            this.lifecycle = BotLifecycle.DEAD;
        }

        return this;
    }

    // ── Getters ─────────────────────────────────────────────────────────

    public UUID getId() { return id; }
    public String getName() { return name; }
    public GameProfile getProfile() { return profile; }
    public BotProfile getTuningProfile() { return tuningProfile; }
    public KitDefinition getKit() { return kit; }
    public ServerPlayerEntity getEntity() { return entity; }
    public com.frameflags.unstablesmppractice.primebot.net.PrimeBotConnection getConnection() { return connection; }
    public com.frameflags.unstablesmppractice.primebot.net.PrimeBotNetworkHandler getNetworkHandler() { return networkHandler; }
    public BotLifecycle getLifecycle() { return lifecycle; }
    public com.frameflags.unstablesmppractice.primebot.actuation.PrimeBotActuator getActuator() { return actuator; }
    public long getMovementPumpTicks() { return movementPumpTicks; }

    public String getFocusTargetName() { return focusTargetName; }

    public void setFocusTargetName(String targetName) {
        this.focusTargetName = targetName == null || targetName.isBlank()
                ? ""
                : targetName.trim();
    }

    public com.frameflags.unstablesmppractice.primebot.perception.PerceptionEngine getPerception() { return perception; }
    public com.frameflags.unstablesmppractice.primebot.perception.observation.WorldState getWorldState() { return perception.getWorldState(); }

    public com.frameflags.unstablesmppractice.primebot.capability.InventorySnapshot getInventorySnapshot() {
        return inventorySnapshots.current();
    }

    public ServerWorld world() {
        return entity != null ? entity.getServerWorld() : null;
    }

    public void tickPerception(long serverTick) {
        if (lifecycle == BotLifecycle.ACTIVE && entity != null) {
            inventorySnapshots.update(entity.getInventory(), entity.getInventory().getSelectedSlot(), serverTick);
            perception.tick(this, world(), serverTick);
        }
    }

    public void tickDecision(long serverTick) {
        if (lifecycle == BotLifecycle.ACTIVE && entity != null) {
            String team = entity.getScoreboardTeam() != null
                    ? entity.getScoreboardTeam().getName()
                    : "";
            com.frameflags.unstablesmppractice.primebot.perception.observation.WorldState state = perception.getWorldState();
            if (state == null) return;
            decision.tick(com.frameflags.unstablesmppractice.primebot.decision.GoalContextFactory.from(
                    serverTick, state, inventorySnapshots.current(), team));
        }
    }

    public com.frameflags.unstablesmppractice.primebot.decision.DecisionSnapshot getDecision() {
        return decision.getSnapshot();
    }

    public com.frameflags.unstablesmppractice.primebot.decision.DecisionEngine getDecisionEngine() {
        return decision;
    }

    public void tickDefense(long serverTick) {
        if (lifecycle == BotLifecycle.ACTIVE && entity != null) {
            String team = entity.getScoreboardTeam() != null
                    ? entity.getScoreboardTeam().getName()
                    : "";
            defense.tick(entity, perception.getWorldState(), inventorySnapshots.current(),
                    team, decision.getSnapshot(), actuator);
        } else {
            defense.reset();
        }
    }

    public com.frameflags.unstablesmppractice.primebot.defense.DefenseController getDefense() {
        return defense;
    }

    public void tickCombat(long serverTick) {
        if (lifecycle == BotLifecycle.ACTIVE && entity != null) {
            String team = entity.getScoreboardTeam() != null
                    ? entity.getScoreboardTeam().getName()
                    : "";
            hazard.tick(entity, perception.getWorldState(), inventorySnapshots.current(),
                    team, decision.getSnapshot(), actuator);
            pearl.tick(entity, perception.getWorldState(), inventorySnapshots.current(),
                    team, decision.getSnapshot(), actuator, mace.isEngaged());
            boolean defenseOwnsHand = defense.wantsMainhand(entity)
                    || defense.isGuardWindowOpen();
            mace.tick(entity, perception.getWorldState(), inventorySnapshots.current(),
                    team, decision.getSnapshot(), actuator,
                    pearl.isActive() && !mace.isEngaged(), defenseOwnsHand);
            boolean maceOwnsHand = mace.getPhase().ownsMainhand();
            equipment.tick(entity, inventorySnapshots.current(), decision.getSnapshot(),
                    defenseOwnsHand, maceOwnsHand, pearl.isActive(), actuator);
            if (maceOwnsHand) {
                combat.suspend();
            } else {
                boolean mainhandGuard = entity.isBlocking()
                        && entity.getActiveHand() == net.minecraft.util.Hand.MAIN_HAND;
                combat.tick(entity, perception.getWorldState(), inventorySnapshots.current(),
                        team, decision.getSnapshot(), actuator,
                        mainhandGuard, defense.isGuardWindowOpen(),
                        hazard.crystalQueuedThisTick(), hazard.crystalDamageThisTick());
            }
            boolean meleeOwnsMovement = maceOwnsHand || combat.isEngaged();
            ranged.tick(entity, perception.getWorldState(),
                    team, decision.getSnapshot(), actuator, meleeOwnsMovement);
        } else {
            hazard.tick(null, null, null, "", null, actuator);
            pearl.tick(null, null, null, "", null, actuator, false);
            mace.tick(null, null, null, "", null, actuator, false, false);
            equipment.tick(null, null, null, false, false, false, actuator);
            combat.tick(null, null, null, "", null, actuator, false, false, false, 0.0);
            ranged.tick(null, null, "", null, actuator, false);
        }
    }

    public com.frameflags.unstablesmppractice.primebot.combat.MeleeController getCombat() {
        return combat;
    }

    public com.frameflags.unstablesmppractice.primebot.combat.MaceController getMace() {
        return mace;
    }

    public com.frameflags.unstablesmppractice.primebot.combat.PearlController getPearl() {
        return pearl;
    }

    public com.frameflags.unstablesmppractice.primebot.combat.RangedController getRanged() {
        return ranged;
    }

    public com.frameflags.unstablesmppractice.primebot.hazard.HazardController getHazard() {
        return hazard;
    }

    public com.frameflags.unstablesmppractice.primebot.equipment.EquipmentController getEquipment() {
        return equipment;
    }

    public com.frameflags.unstablesmppractice.primebot.loot.LootController getLoot() {
        return loot;
    }

    public void tickNavigation(long serverTick) {
        if (lifecycle == BotLifecycle.ACTIVE && entity != null) {
            String team = entity.getScoreboardTeam() != null
                    ? entity.getScoreboardTeam().getName()
                    : "";
            com.frameflags.unstablesmppractice.primebot.perception.observation.WorldState state = perception.getWorldState();
            com.frameflags.unstablesmppractice.primebot.decision.DecisionSnapshot snapshot = decision.getSnapshot();
            boolean maceOwnsHand = mace.getPhase().ownsMainhand();
            boolean crystalPending = hazard.hasPendingCrystal();
            navigation.tick(entity, state, team, snapshot, actuator,
                    maceOwnsHand, entity.isGliding(), crystalPending, hazard.getPendingAnchor());
            if (!crystalPending) {
                loot.tick(entity, state, inventorySnapshots.current(), snapshot,
                        navigation, actuator, maceOwnsHand, entity.isGliding());
            }
        } else {
            navigation.reset();
            loot.reset(navigation);
        }
    }

    public com.frameflags.unstablesmppractice.primebot.navigation.NavigationController getNavigation() {
        return navigation;
    }

    public void tickActuation() {
        if (lifecycle == BotLifecycle.ACTIVE && entity != null) {
            double fallBefore = entity.fallDistance;
            entity.setNoGravity(false);
            actuator.apply(entity);
            Vec3d knockback = networkHandler.consumePendingVelocity();
            int knockbackDelay = tuningProfile.humanization().knockbackDelayTicks();
            if (knockback != null && knockbackDelay <= 0) {
                entity.setVelocityClient(knockback);
            } else if (knockback != null) {
                knockbackQueue.enqueue(entity.getServerWorld().getTime(), knockbackDelay, knockback);
            }
            Vec3d delayed = knockbackQueue.drain(entity.getServerWorld().getTime());
            if (delayed != null) {
                entity.setVelocityClient(delayed);
            }
            boolean maceSmash = fallBefore > 0.0 && entity.fallDistance <= 0.0;
            entity.tickMovement();
            entity.setNoGravity(true);
            if (maceSmash) {
                trackedFallDistance = 0.0;
                landingGraceTicks = FALL_GRACE_TICKS;
                mace.onFallReset();
            }
            updateFallDistance();
            movementPumpTicks++;
        }
    }

    private void updateFallDistance() {
        ServerPlayerEntity player = entity;
        double y = player.getY();
        double deltaY = y - lastPhysicsY;
        if (Double.isNaN(lastPhysicsY) || Math.abs(deltaY) > MAX_PHYSICS_STEP) {
            trackedFallDistance = 0.0;
            landingGraceTicks = 0;
        } else if (player.isGliding()) {
            trackedFallDistance = 0.0;
            landingGraceTicks = 0;
        } else if (deltaY < 0.0 && !inWater(player)) {
            trackedFallDistance += -deltaY;
        } else if (inWater(player)) {
            trackedFallDistance = 0.0;
            landingGraceTicks = 0;
        } else if (deltaY > 0.0) {
            landingGraceTicks = 0;
        }
        if (player.isOnGround()) {
            if (landingGraceTicks > 0) {
                landingGraceTicks--;
            } else if (trackedFallDistance > 0.0) {
                applyLanding(trackedFallDistance);
            }
            trackedFallDistance = 0.0;
        }
        lastPhysicsY = y;
        player.fallDistance = trackedFallDistance;
    }

    private void applyLanding(double fallDistance) {
        ServerPlayerEntity player = entity;
        if (player.isCreative() || player.isSpectator() || inWater(player)) return;
        if (!(player.getServerWorld() instanceof ServerWorld world)) return;
        BlockPos landingPos = player.getLandingPos();
        BlockState landingState = world.getBlockState(landingPos);
        landingState.getBlock().onLandedUpon(world, landingState, landingPos, player, fallDistance);
        player.onLanding();
    }

    private static boolean inWater(ServerPlayerEntity player) {
        return player.isTouchingWater()
                || player.getServerWorld().getFluidState(player.getBlockPos()).isIn(FluidTags.WATER);
    }

    private void requireState(BotLifecycle expected) {
        if (lifecycle != expected) {
            throw new IllegalStateException(
                    "Expected lifecycle " + expected + " but was " + lifecycle);
        }
    }

    private void closeConnection() {
        if (connection != null) {
            try {
                connection.close();
            } catch (Exception e) {
                LOGGER.warn("[PrimeBot] Error closing connection for '{}'", name, e);
            }
        }
    }

    private void destroyQuietly(MinecraftServer server) {
        try { disconnect(server); } catch (Exception ignored) {}
    }

    private static String fmt(double v) {
        return String.format("%.1f", v);
    }

    @Override
    public String toString() {
        return "PrimeBotPlayerEntity{name='" + name + "', id=" + id
                + ", lifecycle=" + lifecycle + '}';
    }
}
