package com.frameflags.unstablesmppractice.primebot.capability;

import net.minecraft.entity.EquipmentSlot;

import java.util.Objects;
import java.util.Optional;

public record ItemDescriptorContext(InventorySlot slot, Optional<EquipmentSlot> equipmentSlot) {

    public ItemDescriptorContext {
        Objects.requireNonNull(slot, "slot");
        equipmentSlot = equipmentSlot == null ? Optional.empty() : equipmentSlot;
    }

    public static ItemDescriptorContext of(InventorySlot slot) {
        return new ItemDescriptorContext(slot, Optional.empty());
    }
}
