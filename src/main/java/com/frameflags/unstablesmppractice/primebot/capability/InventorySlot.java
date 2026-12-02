package com.frameflags.unstablesmppractice.primebot.capability;

import net.minecraft.entity.EquipmentSlot;

public record InventorySlot(Section section, int index) {

    public enum Section {
        MAIN,
        ARMOR,
        OFFHAND
    }

    public static InventorySlot main(int index) {
        return new InventorySlot(Section.MAIN, requireMainIndex(index));
    }

    public static InventorySlot hotbar(int index) {
        if (index < 0 || index > 8) {
            throw new IllegalArgumentException("hotbar index out of range: " + index);
        }
        return new InventorySlot(Section.MAIN, index);
    }

    public static InventorySlot armor(EquipmentSlot slot) {
        if (slot == null) {
            throw new IllegalArgumentException("armor slot must not be null");
        }
        return new InventorySlot(Section.ARMOR, armorIndex(slot));
    }

    public static InventorySlot offhand() {
        return new InventorySlot(Section.OFFHAND, 0);
    }

    private static int requireMainIndex(int index) {
        if (index < 0 || index > 35) {
            throw new IllegalArgumentException("main index out of range: " + index);
        }
        return index;
    }

    private static int armorIndex(EquipmentSlot slot) {
        return switch (slot) {
            case FEET -> 0;
            case LEGS -> 1;
            case CHEST -> 2;
            case HEAD -> 3;
            default -> throw new IllegalArgumentException("not an armor slot: " + slot);
        };
    }
}
