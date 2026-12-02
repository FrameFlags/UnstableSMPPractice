package com.frameflags.unstablesmppractice.primebot.actuation;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

import java.util.Objects;

@FunctionalInterface
public interface BotAction {
    void execute(net.minecraft.server.network.ServerPlayerEntity player);

    record Attack(Entity target) implements BotAction {
        public Attack {
            Objects.requireNonNull(target, "target");
        }
        @Override
        public void execute(ServerPlayerEntity player) {
            if (player == null || player.isRemoved() || target.isRemoved()) return;
            player.attack(target);
            player.swingHand(net.minecraft.util.Hand.MAIN_HAND);
        }
    }

    record AttackCrystal(BlockPos base) implements BotAction {
        public AttackCrystal {
            Objects.requireNonNull(base, "base");
        }
        @Override
        public void execute(ServerPlayerEntity player) {
            if (player == null || player.isRemoved()) return;
            Box volume = new Box(
                    base.getX(), base.getY() + 1.0, base.getZ(),
                    base.getX() + 1.0, base.getY() + 3.0, base.getZ() + 1.0);
            BlockPos above = base.up();
            for (EndCrystalEntity crystal : player.getEntityWorld().getEntitiesByClass(
                    EndCrystalEntity.class, volume, EndCrystalEntity::isAlive)) {
                if (!crystal.getBlockPos().equals(above)) continue;
                player.attack(crystal);
                player.swingHand(net.minecraft.util.Hand.MAIN_HAND);
                return;
            }
        }
    }

    record UseItem(net.minecraft.util.Hand hand) implements BotAction {
        public UseItem {
            Objects.requireNonNull(hand, "hand");
        }
        @Override
        public void execute(ServerPlayerEntity player) {
            if (player == null || player.isRemoved()) return;
            ItemStack stack = player.getStackInHand(hand);
            player.interactionManager.interactItem(player, player.getEntityWorld(), stack, hand);
        }
    }

    record UseItemAt(net.minecraft.util.Hand hand, float yaw, float pitch) implements BotAction {
        public UseItemAt {
            Objects.requireNonNull(hand, "hand");
        }
        @Override
        public void execute(ServerPlayerEntity player) {
            if (player == null || player.isRemoved()) return;
            player.setYaw(yaw);
            player.setPitch(pitch);
            player.setHeadYaw(yaw);
            player.setBodyYaw(yaw);
            ItemStack stack = player.getStackInHand(hand);
            player.interactionManager.interactItem(player, player.getEntityWorld(), stack, hand);
        }
    }

    record ClearActiveItem() implements BotAction {
        @Override
        public void execute(ServerPlayerEntity player) {
            if (player == null || player.isRemoved()) return;
            player.clearActiveItem();
        }
    }

    record ReleaseUseItem() implements BotAction {
        @Override
        public void execute(ServerPlayerEntity player) {
            if (player == null || player.isRemoved()) return;
            player.stopUsingItem();
        }
    }

    record InteractEntity(Entity target, net.minecraft.util.Hand hand) implements BotAction {
        public InteractEntity {
            Objects.requireNonNull(target, "target");
            Objects.requireNonNull(hand, "hand");
        }
        @Override
        public void execute(ServerPlayerEntity player) {
            if (player == null || player.isRemoved() || target.isRemoved()) return;
            player.interact(target, hand);
        }
    }

    record InteractBlock(net.minecraft.util.Hand hand, BlockHitResult hitResult) implements BotAction {
        public InteractBlock {
            Objects.requireNonNull(hand, "hand");
            Objects.requireNonNull(hitResult, "hitResult");
        }
        @Override
        public void execute(ServerPlayerEntity player) {
            if (player == null || player.isRemoved()) return;
            ItemStack stack = player.getStackInHand(hand);
            player.interactionManager.interactBlock(player, player.getEntityWorld(), stack, hand, hitResult);
        }
    }

    record SelectHotbarSlot(int slot) implements BotAction {
        public SelectHotbarSlot {
            if (slot < 0 || slot > 8) throw new IllegalArgumentException("Hotbar slot must be in range [0, 8], but was " + slot);
        }
        @Override
        public void execute(ServerPlayerEntity player) {
            if (player == null || player.isRemoved()) return;
            player.getInventory().setSelectedSlot(slot);
        }
    }

    record StartGliding() implements BotAction {
        @Override
        public void execute(ServerPlayerEntity player) {
            if (player == null || player.isRemoved()) return;
            player.checkGliding();
        }
    }

    record StopGliding() implements BotAction {
        @Override
        public void execute(ServerPlayerEntity player) {
            if (player == null || player.isRemoved()) return;
            player.stopGliding();
        }
    }

    record SwapChestWithHotbar(int slot) implements BotAction {
        public SwapChestWithHotbar {
            if (slot < 0 || slot > 8) throw new IllegalArgumentException("Hotbar slot must be in range [0, 8], but was " + slot);
        }
        @Override
        public void execute(ServerPlayerEntity player) {
            if (player == null || player.isRemoved()) return;
            ItemStack chest = player.getEquippedStack(EquipmentSlot.CHEST).copy();
            ItemStack hotbar = player.getInventory().getStack(slot).copy();
            player.equipStack(EquipmentSlot.CHEST, hotbar);
            player.getInventory().setStack(slot, chest);
        }
    }

    record SwapOffhandWithSlot(int slot) implements BotAction {
        public SwapOffhandWithSlot {
            if (slot < 0 || slot > 35) throw new IllegalArgumentException("Inventory slot must be in range [0, 35], but was " + slot);
        }
        @Override
        public void execute(ServerPlayerEntity player) {
            if (player == null || player.isRemoved()) return;
            net.minecraft.entity.player.PlayerInventory inventory = player.getInventory();
            ItemStack source = inventory.getStack(slot).copy();
            if (source.isEmpty()) return;
            ItemStack offhand = inventory.getStack(net.minecraft.entity.player.PlayerInventory.OFF_HAND_SLOT).copy();
            inventory.setStack(net.minecraft.entity.player.PlayerInventory.OFF_HAND_SLOT, source);
            inventory.setStack(slot, offhand);
        }
    }

    record SwapInventoryWithHotbarSlot(int inventorySlot, int hotbarSlot) implements BotAction {
        public SwapInventoryWithHotbarSlot {
            if (inventorySlot < 0 || inventorySlot >= 36) throw new IllegalArgumentException("Inventory slot must be in range [0, 35], but was " + inventorySlot);
            if (hotbarSlot < 0 || hotbarSlot > 8) throw new IllegalArgumentException("Hotbar slot must be in range [0, 8], but was " + hotbarSlot);
        }
        @Override
        public void execute(ServerPlayerEntity player) {
            if (player == null || player.isRemoved()) return;
            net.minecraft.entity.player.PlayerInventory inventory = player.getInventory();
            ItemStack source = inventory.getStack(inventorySlot).copy();
            if (source.isEmpty()) return;
            ItemStack hotbar = inventory.getStack(hotbarSlot).copy();
            inventory.setStack(hotbarSlot, source);
            inventory.setStack(inventorySlot, hotbar);
        }
    }

    record EquipArmor(int sourceIndex, EquipmentSlot target) implements BotAction {
        public EquipArmor {
            if (sourceIndex < 0 || sourceIndex >= 36) throw new IllegalArgumentException("Armor source must be a main inventory index in [0, 35], but was " + sourceIndex);
            if (armorIndex(target) < 0) throw new IllegalArgumentException("Not an armor slot: " + target);
        }
        @Override
        public void execute(ServerPlayerEntity player) {
            if (player == null || player.isRemoved()) return;
            net.minecraft.entity.player.PlayerInventory inventory = player.getInventory();
            ItemStack candidate = inventory.getStack(sourceIndex);
            if (candidate.isEmpty()) return;
            int wornIndex = armorIndex(target);
            ItemStack worn = inventory.getStack(wornIndex).copy();
            inventory.setStack(wornIndex, candidate.copy());
            inventory.setStack(sourceIndex, worn);
        }
        private static int armorIndex(EquipmentSlot slot) {
            if (slot == null) return -1;
            return switch (slot) { case FEET -> 36; case LEGS -> 37; case CHEST -> 38; case HEAD -> 39; default -> -1; };
        }
    }

    record SwingHand(net.minecraft.util.Hand hand) implements BotAction {
        public SwingHand { Objects.requireNonNull(hand, "hand"); }
        @Override
        public void execute(ServerPlayerEntity player) {
            if (player == null || player.isRemoved()) return;
            player.swingHand(hand);
        }
    }
}
