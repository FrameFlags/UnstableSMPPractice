package com.frameflags.unstablesmppractice;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Server-authoritative practice session: owns the timer, soldiers and victory detection. */
public final class PracticeSession {
    private static final Map<UUID, PracticeSession> SESSIONS = new HashMap<>();

    private final ServerPlayerEntity player;
    private final int levelId;
    private final int mapId;
    private final String kitId;
    private final Set<UUID> soldiers = new HashSet<>();
    private int ticks;
    private boolean finished;

    private PracticeSession(ServerPlayerEntity player, int levelId, int mapId, String kitId) {
        this.player = player;
        this.levelId = levelId;
        this.mapId = mapId;
        this.kitId = kitId;
    }

    public static void start(ServerPlayerEntity player, int levelId, int mapId, String kitId) {
        ContentData.LevelDef level = PracticeContent.level(levelId);
        ContentData.KitDef kit = PracticeContent.kit(kitId);
        if (level == null || kit == null) {
            player.sendMessage(Text.literal("[Unstable SMP Practice] Unknown level or kit."), false);
            return;
        }

        ServerWorld world = player.getServerWorld();
        boolean isBundledFightWorld = world.getServer().getSaveProperties().getLevelName().contains("UnstableSMP_LawFight");

        double playerX, playerY, playerZ, botBaseX, botBaseZ, botY;
        if (isBundledFightWorld) {
            // Use the world's spawn point as the arena center for bundled maps
            int spawnX = world.getLevelData().getSpawnPos().getX();
            int spawnY = world.getLevelData().getSpawnPos().getY();
            int spawnZ = world.getLevelData().getSpawnPos().getZ();
            // Find a safe Y at spawn
            int safeY = spawnY;
            net.minecraft.core.BlockPos.MutableBlockPos check = new net.minecraft.core.BlockPos.MutableBlockPos(spawnX, spawnY, spawnZ);
            // Search upward for air
            for (int y = spawnY; y < spawnY + 60; y++) {
                check.set(spawnX, y, spawnZ);
                if (world.getBlockState(check).isAir() && world.getBlockState(check.above()).isAir()) {
                    safeY = y;
                    break;
                }
            }
            playerX = spawnX + 0.5;
            playerY = safeY;
            playerZ = spawnZ - 8.0;
            botBaseX = spawnX + 0.5;
            botBaseZ = spawnZ + 8.0;
            botY = safeY;
        } else {
            ArenaManager.prepare(world, mapId);
            playerX = ArenaManager.CENTER_X;
            playerY = ArenaManager.FLOOR_Y + 1;
            playerZ = ArenaManager.CENTER_Z - 8;
            botBaseX = ArenaManager.CENTER_X;
            botBaseZ = ArenaManager.CENTER_Z + 8;
            botY = ArenaManager.FLOOR_Y + 1;
        }

        player.teleport(world, playerX, playerY, playerZ, 0.0f, 0.0f);
        SoldierFactory.applyKit(player, kit);

        PracticeSession session = new PracticeSession(player, levelId, mapId, kitId);
        session.spawn(world, level, botBaseX, botBaseZ, botY);
        SESSIONS.put(player.getUuid(), session);

        player.sendMessage(Text.literal("[Unstable SMP Practice] Level " + levelId + ": " + level.name), false);
        UnstableSMPPractice.LOGGER.info("USP_SESSION_START: level={} kit={} soldiers={}",
                levelId, kitId, session.soldiers.size());
    }

    private void spawn(ServerWorld world, ContentData.LevelDef level, double botBaseX, double botBaseZ, double botY) {
        int index = 0;
        int total = totalCount(level);
        for (ContentData.WaveDef wave : level.waves) {
            for (int i = 0; i < wave.count; i++) {
                // Spread bots in a line/arc on their side
                double spread = (index - (total - 1) / 2.0) * 1.5;
                double x = botBaseX + spread;
                double z = botBaseZ + (index % 3) * 2.0; // slight depth variation
                // Keep within reasonable bounds
                x = Math.max(botBaseX - 30, Math.min(botBaseX + 30, x));
                z = Math.max(botBaseZ - 5, Math.min(botBaseZ + 20, z));
                LivingEntity soldier = SoldierFactory.spawnSoldier(world, wave.kind, x, botY, z);
                soldiers.add(soldier.getUuid());
                index++;
            }
        }
    }

    private static int totalCount(ContentData.LevelDef level) {
        int total = 0;
        for (ContentData.WaveDef wave : level.waves) {
            total += wave.count;
        }
        return total;
    }

    public static void tick(MinecraftServer server) {
        // Suppress natural hostiles, but never touch our tagged soldiers.
        if (server.getTicks() % 100 == 0) {
            Box everything = new Box(-30_000_000, -64, -30_000_000, 30_000_000, 320, 30_000_000);
            for (ServerWorld world : server.getWorlds()) {
                for (HostileEntity hostile : world.getEntitiesByClass(HostileEntity.class, everything,
                        entity -> !entity.getCommandTags().contains(SoldierFactory.SOLDIER_TAG))) {
                    hostile.discard();
                }
            }
        }

        Iterator<Map.Entry<UUID, PracticeSession>> sessions = SESSIONS.entrySet().iterator();
        while (sessions.hasNext()) {
            PracticeSession session = sessions.next().getValue();
            if (session.player.isRemoved() || !session.player.isAlive()) {
                sessions.remove();
                continue;
            }
            session.tickOne(server);
        }
    }

    private void tickOne(MinecraftServer server) {
        if (finished) {
            return;
        }
        ticks++;

        Iterator<UUID> iterator = soldiers.iterator();
        while (iterator.hasNext()) {
            Entity soldier = player.getServerWorld().getEntity(iterator.next());
            if (soldier == null || !soldier.isAlive()) {
                iterator.remove();
            }
        }

        if (soldiers.isEmpty()) {
            finished = true;
            ServerPlayNetworking.send(player, new PracticeNetworking.WinPayload(levelId, mapId, kitId, ticks));
            UnstableSMPPractice.LOGGER.info("USP_SESSION_WIN: level={} ticks={} seconds={}",
                    levelId, ticks, String.format("%.2f", ticks / 20.0));
        }
    }
}
