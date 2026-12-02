package com.frameflags.unstablesmppractice.primebot.bot;

import net.minecraft.util.math.Vec3d;

import java.util.ArrayDeque;

public final class BotKnockbackQueue {

    private record Pending(long dueTick, Vec3d velocity) {}

    private final ArrayDeque<Pending> pending = new ArrayDeque<>();

    public void enqueue(long now, int delayTicks, Vec3d velocity) {
        if (velocity == null || delayTicks <= 0) return;
        pending.addLast(new Pending(now + delayTicks, velocity));
    }

    public Vec3d drain(long now) {
        Vec3d due = null;
        while (!pending.isEmpty() && pending.peekFirst().dueTick() <= now) {
            due = pending.removeFirst().velocity();
        }
        return due;
    }

    public void clear() {
        pending.clear();
    }

    public int size() {
        return pending.size();
    }
}
