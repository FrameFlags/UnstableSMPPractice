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
        ArenaManager.prepare(world, mapId);
        player.teleport(world, ArenaManager.CENTER_X, ArenaManager.FLOOR_Y + 1, ArenaManager.CENTER_Z, 0.0f, 0.0f);
        SoldierFactory.applyKit(player, kit);

        PracticeSession session = new PracticeSession(player, levelId, mapId, kitId);
        session.spawn(world, level);
        SESSIONS.put(player.getUuid(), session);

        player.sendMessage(Text.literal("[Unstable SMP Practice] Level " + levelId + ": " + level.name), false);
        UnstableSMPPractice.LOGGER.info("USP_SESSION_START: level={} kit={} soldiers={}",
                levelId, kitId, session.soldiers.size());
    }

    private void spawn(ServerWorld world, ContentData.LevelDef level) {
        int index = 0;
        for (ContentData.WaveDef wave : level.waves) {
            for (int i = 0; i < wave.count; i++) {
                double angle = (index * 2.399963) % (Math.PI * 2.0);
                double radius = 6.0 + (index % 7);
                double x = ArenaManager.CENTER_X + Math.cos(angle) * radius;
                double z = ArenaManager.CENTER_Z + Math.sin(angle) * radius;
                LivingEntity soldier = SoldierFactory.spawnSoldier(world, wave.kind, x, ArenaManager.FLOOR_Y + 1, z);
                soldiers.add(soldier.getUuid());
                index++;
            }
        }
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
