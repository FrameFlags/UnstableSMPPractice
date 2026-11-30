package com.frameflags.unstablesmppractice;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.WitherSkeletonEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

/** Builds vanilla-mob soldiers and applies the selected player kit. */
public final class SoldierFactory {
    public static final String SOLDIER_TAG = "usp_soldier";

    private SoldierFactory() {
    }

    public static void applyKit(ServerPlayerEntity player, ContentData.KitDef kit) {
        World world = player.getWorld();
        Registry<net.minecraft.enchantment.Enchantment> enchantments =
                world.getRegistryManager().get(RegistryKeys.ENCHANTMENT);

        for (ContentData.KitItem kitItem : kit.items) {
            if (kitItem == null || kitItem.item == null) {
                continue;
            }
            Identifier id = Identifier.tryParse(kitItem.item);
            if (id == null) {
                continue;
            }
            Item item = Registries.ITEM.get(id);
            if (item == null || item == Items.AIR) {
                continue;
            }
            ItemStack stack = new ItemStack(item, Math.max(1, kitItem.count));
            if (kitItem.enchantments != null) {
                for (var entry : kitItem.enchantments.entrySet()) {
                    Identifier enchantId = Identifier.tryParse(entry.getKey());
                    RegistryEntry<net.minecraft.enchantment.Enchantment> enchantment =
                            enchantId == null ? null : enchantments.getEntry(enchantId).orElse(null);
                    if (enchantment != null && entry.getValue() != null) {
                        stack.addEnchantment(enchantment, entry.getValue());
                    }
                }
            }
            EquipmentSlot slot = slotFor(kitItem.item);
            if (slot != null) {
                player.equipStack(slot, stack);
            } else {
                player.getInventory().insertStack(stack);
            }
        }

        setBase(player, EntityAttributes.GENERIC_MAX_HEALTH, 20.0 + kit.health_bonus);
        player.setHealth(player.getMaxHealth());
        setBase(player, EntityAttributes.GENERIC_ATTACK_DAMAGE, 1.0 + kit.damage_bonus);
        setBase(player, EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.1 + kit.speed_bonus);
    }

    public static MobEntity spawnSoldier(ServerWorld world, String kind, double x, double y, double z) {
        boolean elite = "elite".equals(kind);
        boolean nullSoldier = "null".equals(kind);
        Registry<net.minecraft.enchantment.Enchantment> enchantments =
                world.getRegistryManager().get(RegistryKeys.ENCHANTMENT);

        MobEntity soldier;
        if (nullSoldier) {
            soldier = new WitherSkeletonEntity(EntityType.WITHER_SKELETON, world);
        } else {
            soldier = new ZombieEntity(world);
        }
        soldier.setPos(x, y, z);

        String label = nullSoldier ? "NULL" : elite ? "High-Ranked LAW Soldier" : "LAW Soldier";
        soldier.setCustomName(Text.literal(label));
        soldier.setCustomNameVisible(true);
        soldier.setPersistent();
        if (soldier instanceof ZombieEntity zombie) {
            zombie.setCanPickUpLoot(false);
        }

        String weapon = nullSoldier ? "minecraft:netherite_sword" : elite ? "minecraft:diamond_sword" : "minecraft:iron_sword";
        int weaponLevel = nullSoldier ? 5 : elite ? 3 : 1;
        soldier.equipStack(EquipmentSlot.MAINHAND,
                enchanted(world, enchantments, weapon, "minecraft:sharpness", weaponLevel));
        String chest = nullSoldier ? "minecraft:netherite_chestplate" : elite ? "minecraft:diamond_chestplate" : "minecraft:iron_chestplate";
        String helmet = nullSoldier ? "minecraft:netherite_helmet" : elite ? "minecraft:diamond_helmet" : "minecraft:iron_helmet";
        soldier.equipStack(EquipmentSlot.CHEST,
                enchanted(world, enchantments, chest, "minecraft:protection", nullSoldier ? 4 : elite ? 2 : 1));
        soldier.equipStack(EquipmentSlot.HEAD,
                enchanted(world, enchantments, helmet, "minecraft:protection", nullSoldier ? 4 : elite ? 2 : 1));
        if (elite || nullSoldier) {
            soldier.equipStack(EquipmentSlot.LEGS,
                    enchanted(world, enchantments, "minecraft:diamond_leggings", "minecraft:protection", 2));
            soldier.equipStack(EquipmentSlot.FEET,
                    enchanted(world, enchantments, "minecraft:diamond_boots", "minecraft:protection", 2));
        }

        setBase(soldier, EntityAttributes.GENERIC_MAX_HEALTH, nullSoldier ? 120.0 : elite ? 60.0 : 30.0);
        setBase(soldier, EntityAttributes.GENERIC_ATTACK_DAMAGE, nullSoldier ? 12.0 : elite ? 7.0 : 4.0);
        setBase(soldier, EntityAttributes.GENERIC_MOVEMENT_SPEED, nullSoldier ? 0.14 : elite ? 0.12 : 0.10);
        soldier.setHealth(soldier.getMaxHealth());
        soldier.addCommandTag(SOLDIER_TAG);

        world.spawnEntity(soldier);
        return soldier;
    }

    private static ItemStack enchanted(World world, Registry<net.minecraft.enchantment.Enchantment> enchantments,
                                       String itemId, String enchantId, int level) {
        Identifier id = Identifier.tryParse(itemId);
        Identifier enchantKey = Identifier.tryParse(enchantId);
        Item item = id == null ? null : Registries.ITEM.get(id);
        if (item == null || item == Items.AIR) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(item);
        if (enchantKey != null) {
            RegistryEntry<net.minecraft.enchantment.Enchantment> enchantment =
                    enchantments.getEntry(enchantKey).orElse(null);
            if (enchantment != null) {
                stack.addEnchantment(enchantment, level);
            }
        }
        return stack;
    }

    private static void setBase(net.minecraft.entity.LivingEntity entity,
                                RegistryEntry<EntityAttribute> attribute, double value) {
        var instance = entity.getAttributeInstance(attribute);
        if (instance != null) {
            instance.setBaseValue(value);
        }
    }

    private static EquipmentSlot slotFor(String itemId) {
        if (itemId.contains("helmet")) return EquipmentSlot.HEAD;
        if (itemId.contains("chestplate")) return EquipmentSlot.CHEST;
        if (itemId.contains("leggings")) return EquipmentSlot.LEGS;
        if (itemId.contains("boots")) return EquipmentSlot.FEET;
        if (itemId.contains("sword") || itemId.contains("axe") || itemId.contains("bow")) return EquipmentSlot.MAINHAND;
        if (itemId.contains("shield")) return EquipmentSlot.OFFHAND;
        return null;
    }
}
