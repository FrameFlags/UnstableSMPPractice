package com.frameflags.unstablesmppractice.primebot.actuation;

import net.minecraft.server.network.ServerPlayerEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayDeque;
import java.util.Objects;
import java.util.Queue;
import java.util.function.Consumer;

public final class ActionQueue implements Iterable<BotAction> {

    private static final Logger LOGGER = LoggerFactory.getLogger("primebot");
    public static final int DEFAULT_MAX_CAPACITY = 16;

    private final int maxCapacity;
    private final Queue<BotAction> queue;

    public ActionQueue() {
        this(DEFAULT_MAX_CAPACITY);
    }

    public ActionQueue(int maxCapacity) {
        if (maxCapacity <= 0) {
            throw new IllegalArgumentException("maxCapacity must be positive, got " + maxCapacity);
        }
        this.maxCapacity = maxCapacity;
        this.queue = new ArrayDeque<>(maxCapacity);
    }

    public boolean enqueue(BotAction action) {
        Objects.requireNonNull(action, "action");
        if (queue.size() >= maxCapacity) {
            LOGGER.warn("[PrimeBot] ActionQueue overflow (max={}); dropping action {}",
                    maxCapacity, action.getClass().getSimpleName());
            return false;
        }
        return queue.offer(action);
    }

    public int drainAndExecute(ServerPlayerEntity player) {
        return drainAndExecute(player, null);
    }

    public int drainAndExecute(ServerPlayerEntity player, Consumer<BotAction> observer) {
        if (queue.isEmpty()) return 0;

        int executed = 0;
        while (!queue.isEmpty()) {
            BotAction action = queue.poll();
            try {
                action.execute(player);
                executed++;
                if (observer != null) {
                    observer.accept(action);
                }
            } catch (Exception e) {
                LOGGER.error("[PrimeBot] Error executing action {}", action.getClass().getSimpleName(), e);
            }
        }
        return executed;
    }

    public boolean hasClearActiveItem() {
        for (BotAction action : queue) {
            if (action instanceof BotAction.ClearActiveItem) {
                return true;
            }
        }
        return false;
    }

    public boolean hasPendingSlotSelection() {
        for (BotAction action : queue) {
            if (action instanceof BotAction.SelectHotbarSlot
                    || action instanceof BotAction.SwapInventoryWithHotbarSlot) {
                return true;
            }
        }
        return false;
    }

    public boolean hasPendingOffhandSwap() {
        for (BotAction action : queue) {
            if (action instanceof BotAction.SwapOffhandWithSlot) {
                return true;
            }
        }
        return false;
    }

    public int size() {
        return queue.size();
    }

    @Override
    public java.util.Iterator<BotAction> iterator() {
        return java.util.List.copyOf(queue).iterator();
    }

    public boolean isEmpty() {
        return queue.isEmpty();
    }

    public void clear() {
        queue.clear();
    }

    public int getMaxCapacity() {
        return maxCapacity;
    }
}
