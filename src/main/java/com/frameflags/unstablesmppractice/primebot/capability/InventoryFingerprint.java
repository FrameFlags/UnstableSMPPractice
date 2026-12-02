package com.frameflags.unstablesmppractice.primebot.capability;

import java.util.List;
import java.util.Objects;

public final class InventoryFingerprint {

    public record SlotState(String itemId, int count, int damage, int maxDamage, int componentsHash) {
        public SlotState {
            itemId = itemId == null ? "" : itemId;
        }
    }

    private final long hash;

    private InventoryFingerprint(long hash) {
        this.hash = hash;
    }

    public static InventoryFingerprint compute(List<SlotState> main, List<SlotState> armor,
                                               SlotState offhand, int selectedSlot) {
        Objects.requireNonNull(main, "main");
        Objects.requireNonNull(armor, "armor");
        Objects.requireNonNull(offhand, "offhand");

        long hash = 0x9E3779B97F4A7C15L;
        hash = mix(hash, selectedSlot);
        for (SlotState state : main) {
            hash = mixSlot(hash, state);
        }
        for (SlotState state : armor) {
            hash = mixSlot(hash, state);
        }
        return new InventoryFingerprint(mixSlot(hash, offhand));
    }

    public long value() {
        return hash;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof InventoryFingerprint that && hash == that.hash;
    }

    @Override
    public int hashCode() {
        return Long.hashCode(hash);
    }

    @Override
    public String toString() {
        return "InventoryFingerprint[" + Long.toUnsignedString(hash) + "]";
    }

    private static long mixSlot(long hash, SlotState state) {
        hash = mix(hash, state.itemId().hashCode());
        hash = mix(hash, state.count());
        hash = mix(hash, state.damage());
        hash = mix(hash, state.maxDamage());
        return mix(hash, state.componentsHash());
    }

    private static long mix(long hash, long value) {
        hash ^= value + 0x9E3779B97F4A7C15L + (hash << 6) + (hash >>> 2);
        return hash;
    }
}
