package com.frameflags.unstablesmppractice.primebot.perception.observation;

import net.minecraft.item.ItemStack;

import java.util.List;

/**
 * Immutable snapshot of an observed player.
 */
public record PlayerObservation(
    EntityObservation base,
    String username,
    float health,
    float maxHealth,
    int foodLevel,
    int armorValue,
    double armorToughness,
    ItemStack mainHandItem,
    ItemStack offHandItem,
    List<ItemStack> armorItems,
    boolean sneaking,
    boolean sprinting,
    boolean blocking,
    boolean usingItem,
    int ping,
    String teamName,
    boolean creative
) {
    public PlayerObservation {
        mainHandItem = mainHandItem == null ? null : mainHandItem.copy();
        offHandItem = offHandItem == null ? null : offHandItem.copy();
        armorItems = armorItems == null ? List.of() : List.copyOf(armorItems.stream().filter(java.util.Objects::nonNull).map(ItemStack::copy).toList());
        teamName = teamName == null ? "" : teamName;
        username = username == null ? "Unknown" : username;
    }

    public int entityId() {
        return base.entityId();
    }

    public double distance() {
        return base.distance();
    }

    public double squaredDistance() {
        return base.squaredDistance();
    }

    public boolean isVisible() {
        return base.isVisible();
    }

    public boolean isLowHealth() {
        return health <= 6.0f;
    }

    public boolean isArmored() {
        return armorValue > 0;
    }
}
