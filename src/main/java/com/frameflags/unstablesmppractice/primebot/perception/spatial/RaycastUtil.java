package com.frameflags.unstablesmppractice.primebot.perception.spatial;

import net.minecraft.entity.Entity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

/**
 * Utility functions for performing deterministic raycasts and line-of-sight determinations in Minecraft 1.21.1.
 */
public final class RaycastUtil {

    private RaycastUtil() {}

    /**
     * Checks if there is an unoccluded visual line of sight between two 3D coordinates.
     */
    public static boolean hasLineOfSight(World world, Vec3d start, Vec3d end, Entity observer) {
        if (world == null || start == null || end == null) return false;
        if (start.squaredDistanceTo(end) < 1e-4) return true;

        RaycastContext context = new RaycastContext(
            start,
            end,
            RaycastContext.ShapeType.VISUAL,
            RaycastContext.FluidHandling.NONE,
            observer
        );

        BlockHitResult hit = world.raycast(context);
        return hit.getType() == HitResult.Type.MISS;
    }

    /**
     * Determines whether an observer entity has visual line of sight to a target entity.
     */
    public static boolean canSeeEntity(World world, Entity observer, Entity target) {
        if (world == null || observer == null || target == null) return false;
        if (observer == target) return true;

        Vec3d eyePos = observer.getEyePos();

        // 1. Direct eye-to-eye test
        Vec3d targetEye = target.getEyePos();
        if (hasLineOfSight(world, eyePos, targetEye, observer)) {
            return true;
        }

        // 2. Eye-to-center test
        Box box = target.getBoundingBox();
        Vec3d center = box.getCenter();
        if (hasLineOfSight(world, eyePos, center, observer)) {
            return true;
        }

        // 3. Eye-to-feet test (0.1 blocks above bottom)
        Vec3d base = new Vec3d(target.getX(), box.minY + 0.1, target.getZ());
        return hasLineOfSight(world, eyePos, base, observer);
    }

    public static BlockHitResult raycastVisual(World world, Vec3d start, Vec3d end, Entity observer) {
        if (world == null || start == null || end == null) {
            return BlockHitResult.createMissed(end != null ? end : Vec3d.ZERO, null, null);
        }
        RaycastContext context = new RaycastContext(
            start,
            end,
            RaycastContext.ShapeType.VISUAL,
            RaycastContext.FluidHandling.NONE,
            observer
        );
        return world.raycast(context);
    }
}
