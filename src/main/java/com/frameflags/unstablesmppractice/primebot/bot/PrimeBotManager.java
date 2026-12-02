package com.frameflags.unstablesmppractice.primebot.bot;

import com.frameflags.unstablesmppractice.primebot.tuning.BotDefinition;
import com.frameflags.unstablesmppractice.primebot.tuning.BotProfile;
import com.frameflags.unstablesmppractice.primebot.tuning.KitDefinition;
import com.frameflags.unstablesmppractice.primebot.tuning.TuningRegistry;

import net.minecraft.entity.Entity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Uuids;
import net.minecraft.util.math.Vec3d;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.Locale;

/**
 * Manages the lifecycle of all PrimeBot instances on a server.
 */
public final class PrimeBotManager {

    private static final Logger LOGGER = LoggerFactory.getLogger("primebot");

    private final MinecraftServer server;
    private final Map<UUID, PrimeBotPlayerEntity> botsById = new LinkedHashMap<>();
    private final Map<String, UUID> nameIndex = new LinkedHashMap<>();
    private record PendingDeath(long notBefore, boolean respawn) {}

    private final Map<UUID, PendingDeath> pendingDeaths = new LinkedHashMap<>();
    private final TickBudget tickBudget = new TickBudget();
    private volatile boolean respawnBots = true;

    private static final int RESPAWN_DELAY_TICKS = 20;

    public PrimeBotManager(MinecraftServer server) {
        this.server = Objects.requireNonNull(server);
    }

    public void setRespawnBots(boolean enabled) {
        this.respawnBots = enabled;
    }

    public enum SpawnResult {
        OK, NAME_TAKEN, INVALID_NAME, WORLD_UNAVAILABLE, ERROR
    }

    public record SpawnOutcome(SpawnResult result, PrimeBotPlayerEntity bot, String detail) {
        public boolean ok() { return result == SpawnResult.OK; }
    }

    public SpawnOutcome spawn(String name, ServerWorld world, Vec3d pos) {
        TuningRegistry registry = TuningRegistry.active();
        BotProfile profile = registry.profile("default").orElseThrow(() ->
                new IllegalStateException("missing built-in profile 'default'"));
        KitDefinition kit = registry.kit("none").orElseThrow(() ->
                new IllegalStateException("missing built-in kit 'none'"));
        return spawn(name, world, pos, profile, kit);
    }

    public SpawnOutcome spawn(String name, ServerWorld world, Vec3d pos,
                              BotProfile profile, KitDefinition kit) {
        return spawn(name, world, pos, profile, kit,
                PrimeBotPlayerEntity.seedFor(Uuids.getOfflinePlayerUuid(name)));
    }

    public SpawnOutcome spawn(String name, ServerWorld world, Vec3d pos,
                              BotProfile profile, KitDefinition kit,
                              long combatSeed) {
        Objects.requireNonNull(profile, "profile");
        Objects.requireNonNull(kit, "kit");
        if (!isValidPlayerName(name)) {
            return new SpawnOutcome(SpawnResult.INVALID_NAME, null,
                    "Name must be 1-16 chars of A-Z a-z 0-9 _");
        }

        String key = name.toLowerCase(Locale.ROOT);
        if (nameIndex.containsKey(key)) {
            return new SpawnOutcome(SpawnResult.NAME_TAKEN, null,
                    "A bot named '" + name + "' already exists");
        }
        if (server.getPlayerManager().getPlayer(name) != null) {
            return new SpawnOutcome(SpawnResult.NAME_TAKEN, null,
                    "A real player named '" + name + "' is online");
        }
        if (world == null) {
            return new SpawnOutcome(SpawnResult.WORLD_UNAVAILABLE, null,
                    "World is null");
        }

        try {
            PrimeBotPlayerEntity bot = PrimeBotPlayerEntity.create(
                    server, world, name, pos, profile, kit, combatSeed);
            botsById.put(bot.getId(), bot);
            nameIndex.put(key, bot.getId());
            return new SpawnOutcome(SpawnResult.OK, bot, null);
        } catch (Exception e) {
            LOGGER.error("[PrimeBot] Failed to spawn '{}'", name, e);
            return new SpawnOutcome(SpawnResult.ERROR, null,
                    e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    public SpawnOutcome spawn(String name, ServerWorld world, Vec3d pos,
                              BotDefinition definition) {
        Objects.requireNonNull(definition, "definition");
        TuningRegistry registry = TuningRegistry.active();

        BotProfile profile = registry.profile(definition.profileId()).orElse(null);
        KitDefinition kit = registry.kit(definition.kitId()).orElse(null);
        if (profile == null || kit == null) {
            String missing = profile == null
                    ? "profile '" + definition.profileId() + "'"
                    : "kit '" + definition.kitId() + "'";
            return new SpawnOutcome(SpawnResult.ERROR, null,
                    "Bot definition '" + definition.id() + "' references missing " + missing);
        }

        SpawnOutcome outcome = spawn(name, world, pos, profile, kit);
        if (outcome.ok()) {
            BotTeamJoiner.apply(outcome.bot().getEntity(), definition.team());
        }
        return outcome;
    }

    public boolean remove(String name) {
        UUID id = nameIndex.get(name.toLowerCase(Locale.ROOT));
        return id != null && remove(id);
    }

    public boolean remove(UUID id) {
        pendingDeaths.remove(id);
        PrimeBotPlayerEntity bot = botsById.remove(id);
        if (bot == null) return false;

        nameIndex.remove(bot.getName().toLowerCase(Locale.ROOT));
        bot.disconnect(server);
        LOGGER.info("[PrimeBot] Removed '{}'", bot.getName());
        return true;
    }

    public int removeAll() {
        List<UUID> ids = new ArrayList<>(botsById.keySet());
        int removed = 0;
        for (UUID id : ids) {
            if (remove(id)) removed++;
        }
        return removed;
    }

    private static final int RESPAWN_DELAY_TICKS = 20;

    private record PendingDeath(long notBefore, boolean respawn) {}

    private final Map<UUID, PendingDeath> pendingDeaths = new LinkedHashMap<>();

    public void handleBotDeath(PrimeBotPlayerEntity bot) {
        if (bot == null) return;
        bot.handleDeath();
        if (bot.getLifecycle() == BotLifecycle.DEAD) {
            pendingDeaths.putIfAbsent(bot.getId(),
                    new PendingDeath((long) server.getTicks() + 20, respawnBots));
        }
    }

    public PrimeBotPlayerEntity respawn(PrimeBotPlayerEntity bot) {
        if (bot == null) return null;
        return bot.respawn(server);
    }

    private void tickRespawns(long serverTick) {
        if (pendingDeaths.isEmpty()) return;

        Iterator<Map.Entry<UUID, PendingDeath>> it = pendingDeaths.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, PendingDeath> entry = it.next();
            PendingDeath pending = entry.getValue();
            if (pending.notBefore() > serverTick) continue;

            PrimeBotPlayerEntity bot = botsById.get(entry.getKey());
            if (bot == null) {
                it.remove();
                continue;
            }
            if (!pending.respawn()) {
                it.remove();
                remove(entry.getKey());
                continue;
            }
            if (bot.getLifecycle() == BotLifecycle.DEAD) {
                respawn(bot);
            }
            if (bot.getLifecycle() == BotLifecycle.ACTIVE) {
                it.remove();
            } else {
                entry.setValue(new PendingDeath(serverTick + 20, true));
            }
        }
    }

    public boolean isBot(ServerPlayerEntity entity) {
        if (entity == null) return false;
        for (PrimeBotPlayerEntity bot : botsById.values()) {
            if (bot.getEntity() == entity) return true;
        }
        return false;
    }

    public boolean isBot(UUID id) {
        return botsById.containsKey(id);
    }

    public Optional<PrimeBotPlayerEntity> byName(String name) {
        UUID id = nameIndex.get(name.toLowerCase(Locale.ROOT));
        return id == null ? Optional.empty() : Optional.ofNullable(botsById.get(id));
    }

    public Optional<PrimeBotPlayerEntity> byId(UUID id) {
        return Optional.ofNullable(botsById.get(id));
    }

    public Collection<PrimeBotPlayerEntity> all() {
        return Collections.unmodifiableCollection(botsById.values());
    }

    public List<String> names() {
        List<String> out = new ArrayList<>(botsById.size());
        for (PrimeBotPlayerEntity b : botsById.values()) out.add(b.getName());
        return out;
    }

    public int count() {
        return botsById.size();
    }

    public MinecraftServer getServer() {
        return server;
    }

    public void tickAll(long serverTick) {
        tickRespawns(serverTick);

        long start = System.nanoTime();
        tickPerceptionAll(serverTick);
        tickBudget.record(TickBudget.Stage.PERCEPTION, System.nanoTime() - start);

        start = System.nanoTime();
        tickDecisionAll(serverTick);
        tickBudget.record(TickBudget.Stage.DECISION, System.nanoTime() - start);

        start = System.nanoTime();
        tickDefenseAll(serverTick);
        tickBudget.record(TickBudget.Stage.DEFENSE, System.nanoTime() - start);

        start = System.nanoTime();
        tickCombatAll(serverTick);
        tickBudget.record(TickBudget.Stage.COMBAT, System.nanoTime() - start);

        start = System.nanoTime();
        tickNavigationAll(serverTick);
        tickBudget.record(TickBudget.Stage.NAVIGATION, System.nanoTime() - start);

        start = System.nanoTime();
        tickActuationAll();
        tickBudget.record(TickBudget.Stage.ACTUATION, System.nanoTime() - start);

        tickBudget.tick();
    }

    public TickBudget getTickBudget() {
        return tickBudget;
    }

    public void tickPerceptionAll(long serverTick) {
        if (botsById.isEmpty()) return;
        List<PrimeBotPlayerEntity> snapshot = new ArrayList<>(botsById.values());
        for (PrimeBotPlayerEntity bot : snapshot) {
            try {
                bot.tickPerception(serverTick);
            } catch (Exception e) {
                LOGGER.error("[PrimeBot] Error during perception pass for '{}'", bot.getName(), e);
            }
        }
    }

    public void tickDecisionAll(long serverTick) {
        if (botsById.isEmpty()) return;
        List<PrimeBotPlayerEntity> snapshot = new ArrayList<>(botsById.values());
        for (PrimeBotPlayerEntity bot : snapshot) {
            try {
                bot.tickDecision(serverTick);
            } catch (Exception e) {
                LOGGER.error("[PrimeBot] Error during decision pass for '{}'", bot.getName(), e);
            }
        }
    }

    public void tickDefenseAll(long serverTick) {
        if (botsById.isEmpty()) return;
        List<PrimeBotPlayerEntity> snapshot = new ArrayList<>(botsById.values());
        for (PrimeBotPlayerEntity bot : snapshot) {
            try {
                bot.tickDefense(serverTick);
            } catch (Exception e) {
                LOGGER.error("[PrimeBot] Error during defense pass for '{}'", bot.getName(), e);
            }
        }
    }

    public void tickCombatAll(long serverTick) {
        if (botsById.isEmpty()) return;
        List<PrimeBotPlayerEntity> snapshot = new ArrayList<>(botsById.values());
        for (PrimeBotPlayerEntity bot : snapshot) {
            try {
                bot.tickCombat(serverTick);
            } catch (Exception e) {
                LOGGER.error("[PrimeBot] Error during combat pass for '{}'", bot.getName(), e);
            }
        }
    }

    public void tickNavigationAll(long serverTick) {
        if (botsById.isEmpty()) return;
        List<PrimeBotPlayerEntity> snapshot = new ArrayList<>(botsById.values());
        for (PrimeBotPlayerEntity bot : snapshot) {
            try {
                bot.tickNavigation(serverTick);
            } catch (Exception e) {
                LOGGER.error("[PrimeBot] Error during navigation pass for '{}'", bot.getName(), e);
            }
        }
    }

    public void tickActuationAll() {
        if (botsById.isEmpty()) return;
        List<PrimeBotPlayerEntity> snapshot = new ArrayList<>(botsById.values());
        List<PrimeBotPlayerEntity> guardLowers = new ArrayList<>();
        List<PrimeBotPlayerEntity> rest = new ArrayList<>();
        for (PrimeBotPlayerEntity bot : snapshot) {
            if (bot.getActuator().hasPendingClearActiveItem()) {
                guardLowers.add(bot);
            } else {
                rest.add(bot);
            }
        }
        for (PrimeBotPlayerEntity bot : guardLowers) actuate(bot);
        for (PrimeBotPlayerEntity bot : rest) actuate(bot);
    }

    private void actuate(PrimeBotPlayerEntity bot) {
        try {
            bot.tickActuation();
        } catch (Exception e) {
            LOGGER.error("[PrimeBot] Error during actuation pass for '{}'", bot.getName(), e);
        }
    }

    public void tick() {
        if (botsById.isEmpty()) return;

        List<PrimeBotPlayerEntity> snapshot = new ArrayList<>(botsById.values());
        for (PrimeBotPlayerEntity bot : snapshot) {
            ServerPlayerEntity entity = bot.getEntity();
            if (entity == null || entity.isRemoved()) {
                BotLifecycle state = bot.getLifecycle();
                if (state == BotLifecycle.DEAD || state == BotLifecycle.RESPAWNING) {
                    continue;
                }
                LOGGER.warn("[PrimeBot] '{}' entity was removed externally; cleaning up", bot.getName());
                remove(bot.getId());
            }
        }
    }

    public static boolean isValidPlayerName(String name) {
        if (name == null || name.isEmpty() || name.length() > 16) return false;
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (!((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')
                    || (c >= '0' && c <= '9') || c == '_')) {
                return false;
            }
        }
        return true;
    }
}
