package com.frameflags.unstablesmppractice;

import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/** A breakable arena pasted into the current world. Terrain outside is untouched vanilla generation. */
public final class ArenaManager {
    public static final int CENTER_X = 10000;
    public static final int CENTER_Z = 10000;
    public static final int FLOOR_Y = 64;
    public static final int RADIUS = 16;

    private ArenaManager() {
    }

    public static void prepare(ServerWorld world) {
        BlockPos.Mutable pos = new BlockPos.Mutable();

        // Clear the interior so repeated attempts always start clean.
        for (int y = FLOOR_Y; y < FLOOR_Y + 10; y++) {
            for (int dx = -RADIUS; dx <= RADIUS; dx++) {
                for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                    world.setBlockState(pos.set(CENTER_X + dx, y, CENTER_Z + dz), Blocks.AIR.getDefaultState());
                }
            }
        }

        // Floor and a four-high wall. Every block is ordinary and breakable.
        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                world.setBlockState(pos.set(CENTER_X + dx, FLOOR_Y - 1, CENTER_Z + dz),
                        Blocks.STONE_BRICKS.getDefaultState());
                if (Math.abs(dx) == RADIUS || Math.abs(dz) == RADIUS) {
                    for (int y = FLOOR_Y; y < FLOOR_Y + 4; y++) {
                        world.setBlockState(pos.set(CENTER_X + dx, y, CENTER_Z + dz),
                                Blocks.COBBLESTONE.getDefaultState());
                    }
                }
            }
        }

        // Corner pillars make the arena readable from a distance.
        for (int dx : new int[]{-RADIUS, RADIUS}) {
            for (int dz : new int[]{-RADIUS, RADIUS}) {
                for (int y = FLOOR_Y + 4; y < FLOOR_Y + 8; y++) {
                    world.setBlockState(pos.set(CENTER_X + dx, y, CENTER_Z + dz),
                            Blocks.STONE_BRICKS.getDefaultState());
                }
            }
        }
    }
}
