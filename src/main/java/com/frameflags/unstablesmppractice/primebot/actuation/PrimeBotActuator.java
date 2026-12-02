package com.frameflags.unstablesmppractice.primebot.actuation;

import com.frameflags.unstablesmppractice.primebot.recording.CombatAction;
import com.frameflags.unstablesmppractice.primebot.recording.RecordingService;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.PlayerInput;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.Objects;

public final class PrimeBotActuator {

    private final String botName;
    private final MovementInputState movementState = new MovementInputState();
    private final RotationActuator rotationActuator = new RotationActuator();
    private final ActionQueue actionQueue = new ActionQueue();

    public PrimeBotActuator(String botName) {
        this.botName = Objects.requireNonNull(botName, "botName");
    }

    public void setMovementIntent(MovementIntent intent) {
        movementState.setIntent(intent);
    }

    public void move(float forward, float strafe) {
        MovementIntent current = movementState.getIntent();
        movementState.setIntent(new MovementIntent(forward, strafe, current.sprint(), current.sneak(), current.jump()));
    }

    public void stopMoving() {
        MovementIntent current = movementState.getIntent();
        movementState.setIntent(new MovementIntent(0.0f, 0.0f, false, current.sneak(), false));
    }

    public void setSprinting(boolean sprint) {
        movementState.setIntent(movementState.getIntent().withSprint(sprint));
    }

    public void setSneaking(boolean sneak) {
        movementState.setIntent(movementState.getIntent().withSneak(sneak));
    }

    public void requestJump() {
        movementState.requestJump();
    }

    public void cancelJump() {
        movementState.cancelJump();
    }

    public void requestDescend() {
        movementState.requestDescend();
    }

    public MovementIntent getMovementIntent() {
        return movementState.getIntent();
    }

    public void rotateTo(float yaw, float pitch) {
        rotationActuator.setTarget(yaw, pitch);
    }

    public void snapTo(float yaw, float pitch) {
        rotationActuator.snapTo(yaw, pitch);
    }

    public void lookAt(Vec3d eyePos, Vec3d targetPos) {
        rotationActuator.setTargetLookAt(eyePos, targetPos);
    }

    public void snapLookAt(Vec3d eyePos, Vec3d targetPos) {
        rotationActuator.snapLookAt(eyePos, targetPos);
    }

    public void setRotationConstraints(RotationConstraints constraints) {
        rotationActuator.setConstraints(constraints);
    }

    public RotationActuator getRotation() {
        return rotationActuator;
    }

    public boolean attack(Entity target) {
        if (actionQueue.hasPendingSlotSelection()) {
            return false;
        }
        return actionQueue.enqueue(new BotAction.Attack(target));
    }

    public boolean attackAfterOwnSelection(Entity target) {
        return actionQueue.enqueue(new BotAction.Attack(target));
    }

    public boolean attackAfterSwappingTo(int slot, Entity target) {
        if (slot < 0 || slot > 8 || target == null || target.isRemoved()) return false;
        if (!actionQueue.enqueue(new BotAction.SelectHotbarSlot(slot))) return false;
        return actionQueue.enqueue(new BotAction.Attack(target));
    }

    public boolean attackCrystal(BlockPos base) {
        return actionQueue.enqueue(new BotAction.AttackCrystal(base));
    }

    public boolean useItem(Hand hand) {
        return actionQueue.enqueue(new BotAction.UseItem(hand));
    }

    public boolean useItemAt(Hand hand, float yaw, float pitch) {
        return actionQueue.enqueue(new BotAction.UseItemAt(hand, yaw, pitch));
    }

    public boolean interactEntity(Entity target, Hand hand) {
        return actionQueue.enqueue(new BotAction.InteractEntity(target, hand));
    }

    public boolean interactBlock(Hand hand, BlockHitResult hitResult) {
        return actionQueue.enqueue(new BotAction.InteractBlock(hand, hitResult));
    }

    public boolean selectHotbarSlot(int slot) {
        return actionQueue.enqueue(new BotAction.SelectHotbarSlot(slot));
    }

    public boolean swingHand(Hand hand) {
        return actionQueue.enqueue(new BotAction.SwingHand(hand));
    }

    public boolean startGliding() {
        return actionQueue.enqueue(new BotAction.StartGliding());
    }

    public boolean stopGliding() {
        return actionQueue.enqueue(new BotAction.StopGliding());
    }

    public boolean swapChestWithHotbar(int slot) {
        return actionQueue.enqueue(new BotAction.SwapChestWithHotbar(slot));
    }

    public boolean swapOffhandWithSlot(int slot) {
        return actionQueue.enqueue(new BotAction.SwapOffhandWithSlot(slot));
    }

    public void holdInHand(int slot, int stagingHotbarSlot) {
        if (slot >= 9) {
            actionQueue.enqueue(new BotAction.SwapInventoryWithHotbarSlot(slot, stagingHotbarSlot));
            actionQueue.enqueue(new BotAction.SelectHotbarSlot(stagingHotbarSlot));
            return;
        }
        actionQueue.enqueue(new BotAction.SelectHotbarSlot(slot));
    }

    public boolean equipArmor(int sourceIndex, EquipmentSlot target) {
        return actionQueue.enqueue(new BotAction.EquipArmor(sourceIndex, target));
    }

    public boolean clearActiveItem() {
        return actionQueue.enqueue(new BotAction.ClearActiveItem());
    }

    public boolean releaseUseItem() {
        return actionQueue.enqueue(new BotAction.ReleaseUseItem());
    }

    public ActionQueue getActionQueue() {
        return actionQueue;
    }

    public boolean hasPendingClearActiveItem() {
        return actionQueue.hasClearActiveItem();
    }

    public void apply(ServerPlayerEntity player) {
        if (player == null || player.isRemoved()) return;

        rotationActuator.applyTo(player);
        movementState.applyTo(player);

        int pendingBeforeDrain = actionQueue.size();
        if (com.frameflags.unstablesmppractice.primebot.recording.RecordingService.isRecordingBots(player)) {
            com.frameflags.unstablesmppractice.primebot.recording.CombatAction.Builder recorded = new com.frameflags.unstablesmppractice.primebot.recording.CombatAction.Builder();
            actionQueue.drainAndExecute(player, action -> accumulate(recorded, action));
            net.minecraft.util.PlayerInput input = player.getPlayerInput();
            if (input == null) {
                input = net.minecraft.util.PlayerInput.DEFAULT;
            }
            com.frameflags.unstablesmppractice.primebot.recording.RecordingService.noteBotTick(player, recorded.build(
                    input.forward(), input.backward(), input.left(), input.right(),
                    input.jump(), input.sneak(), input.sprint()));
        } else {
            actionQueue.drainAndExecute(player);
        }

        ActuatorDiagnostics.logIfDebug(botName, movementState.getIntent(), rotationActuator, pendingBeforeDrain);
    }

    private static void accumulate(com.frameflags.unstablesmppractice.primebot.recording.CombatAction.Builder builder, BotAction action) {
        if (action instanceof BotAction.Attack || action instanceof BotAction.AttackCrystal) {
            builder.attack();
        } else if (action instanceof BotAction.UseItem || action instanceof BotAction.UseItemAt
                || action instanceof BotAction.InteractEntity || action instanceof BotAction.InteractBlock) {
            builder.use();
        } else if (action instanceof BotAction.ReleaseUseItem) {
            builder.release();
        } else if (action instanceof BotAction.ClearActiveItem) {
            builder.clearUse();
        } else if (action instanceof BotAction.SwingHand) {
            builder.swing();
        } else if (action instanceof BotAction.SelectHotbarSlot select) {
            builder.hotbarSlot(select.slot());
        } else if (action instanceof BotAction.SwapChestWithHotbar swap) {
            builder.inventory();
            if (swap.slot() <= 8) {
                builder.hotbarSlot(swap.slot());
            }
        } else if (action instanceof BotAction.SwapOffhandWithSlot swap) {
            builder.inventory();
            if (swap.slot() <= 8) {
                builder.hotbarSlot(swap.slot());
            }
        } else if (action instanceof BotAction.SwapInventoryWithHotbarSlot swap) {
            builder.inventory().hotbarSlot(swap.hotbarSlot());
        } else if (action instanceof BotAction.EquipArmor) {
            builder.inventory();
        } else if (action instanceof BotAction.StartGliding || action instanceof BotAction.StopGliding) {
            builder.glide();
        }
    }

    public void reset() {
        movementState.reset();
        actionQueue.clear();
        rotationActuator.setConstraints(RotationConstraints.INSTANT);
    }
}
