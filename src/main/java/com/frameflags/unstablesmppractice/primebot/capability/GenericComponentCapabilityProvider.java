package com.frameflags.unstablesmppractice.primebot.capability;

import net.minecraft.block.CobwebBlock;
import net.minecraft.block.RespawnAnchorBlock;
import net.minecraft.block.TntBlock;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.component.type.DeathProtectionComponent;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.AxeItem;
import net.minecraft.item.BlockItem;
import net.minecraft.item.BowItem;
import net.minecraft.item.BucketItem;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.EnderPearlItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.MaceItem;
import net.minecraft.item.WindChargeItem;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Identifier;

import java.util.EnumSet;
import java.util.Set;

public final class GenericComponentCapabilityProvider implements ItemCapabilityProvider {

    private static final Identifier ID = Identifier.of("primebot", "generic-components");

    @Override
    public Identifier getId() {
        return ID;
    }

    @Override
    public int getPriority() {
        return 0;
    }

    @Override
    public boolean supports(ItemStack stack) {
        return stack != null && !stack.isEmpty();
    }

    public static boolean disablesShields(ItemStack stack) {
        return stack != null && !stack.isEmpty()
                && (stack.isIn(ItemTags.AXES) || stack.getItem() instanceof AxeItem);
    }

    public static boolean smashes(ItemStack stack) {
        return stack != null && !stack.isEmpty()
                && (stack.contains(DataComponentTypes.KINETIC_WEAPON)
                    || stack.getItem() instanceof MaceItem);
    }

    @Override
    public Set<ItemCapability> getCapabilities(ItemStack stack, ItemDescriptorContext context) {
        EnumSet<ItemCapability> granted = EnumSet.noneOf(ItemCapability.class);
        if (stack == null || stack.isEmpty()) {
            return granted;
        }

        if (stack.contains(DataComponentTypes.FOOD)) {
            granted.add(ItemCapability.CONSUME_HEAL);
        } else if (stack.contains(DataComponentTypes.CONSUMABLE)
                || stack.contains(DataComponentTypes.POTION_CONTENTS)) {
            granted.add(ItemCapability.CONSUME_BUFF);
        }

        if (stack.contains(DataComponentTypes.BLOCKS_ATTACKS)) {
            granted.add(ItemCapability.DEFENSE_BLOCK);
        }

        DeathProtectionComponent deathProtection = stack.get(DataComponentTypes.DEATH_PROTECTION);
        if (deathProtection != null && !deathProtection.deathEffects().isEmpty()) {
            granted.add(ItemCapability.DEATH_PROTECTION);
        }

        if (stack.contains(DataComponentTypes.WEAPON)
                || stack.contains(DataComponentTypes.KINETIC_WEAPON)
                || stack.isIn(ItemTags.SWORDS)
                || hasAttackDamage(stack)) {
            granted.add(ItemCapability.MELEE_STRIKE);
        }

        if (disablesShields(stack)) {
            granted.add(ItemCapability.MELEE_STRIKE);
            granted.add(ItemCapability.SHIELD_BREAK);
        }

        if (smashes(stack)) {
            granted.add(ItemCapability.SMASH_ATTACK);
        }

        if (stack.getItem() instanceof BowItem || stack.getItem() instanceof CrossbowItem
                || stack.contains(DataComponentTypes.CHARGED_PROJECTILES)) {
            granted.add(ItemCapability.RANGED_PROJECTILE);
        }

        if (stack.isIn(ItemTags.ARROWS) || CrossbowItem.isCharged(stack)) {
            granted.add(ItemCapability.RANGED_AMMO);
        }

        if (stack.getItem() instanceof EnderPearlItem) {
            granted.add(ItemCapability.MOBILITY_TELEPORT);
        }

        if (stack.getItem() instanceof WindChargeItem) {
            granted.add(ItemCapability.MOBILITY_PROPEL);
        }

        if (stack.contains(DataComponentTypes.GLIDER)) {
            granted.add(ItemCapability.GLIDE);
        }

        if (stack.contains(DataComponentTypes.FIREWORKS)) {
            granted.add(ItemCapability.AERIAL_BOOST);
        }

        if (stack.getItem() instanceof BucketItem bucket) {
            if (bucket.getFluid() == Fluids.WATER) {
                granted.add(ItemCapability.TERRAIN_CLUTCH);
            } else if (bucket.getFluid() == Fluids.LAVA) {
                granted.add(ItemCapability.AREA_DENIAL);
            }
        }

        if (stack.getItem() instanceof BlockItem blockItem) {
            if (blockItem.getBlock() instanceof TntBlock
                    || blockItem.getBlock() instanceof RespawnAnchorBlock
                    || stack.getItem() instanceof net.minecraft.item.EndCrystalItem) {
                granted.add(ItemCapability.EXPLOSIVE_HAZARD);
            }
            if (blockItem.getBlock() instanceof CobwebBlock) {
                granted.add(ItemCapability.AREA_DENIAL);
            }
        } else if (stack.getItem() instanceof net.minecraft.item.EndCrystalItem) {
            granted.add(ItemCapability.EXPLOSIVE_HAZARD);
        }

        return granted;
    }

    private static boolean hasAttackDamage(ItemStack stack) {
        AttributeModifiersComponent attributes = stack.get(DataComponentTypes.ATTRIBUTE_MODIFIERS);
        if (attributes == null) {
            return false;
        }
        return attributes.modifiers().stream()
                .anyMatch(entry -> entry.attribute().equals(EntityAttributes.ATTACK_DAMAGE));
    }
}
