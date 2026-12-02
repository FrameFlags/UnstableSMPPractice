package com.frameflags.unstablesmppractice.primebot.net;

import net.minecraft.network.DisconnectionInfo;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ConnectedClientData;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

import io.netty.channel.ChannelFutureListener;

public final class PrimeBotNetworkHandler extends ServerPlayNetworkHandler {

    private final PrimeBotConnection botConnection;

    private Vec3d pendingVelocity;

    public PrimeBotNetworkHandler(MinecraftServer server,
                                  ServerPlayerEntity player,
                                  ConnectedClientData clientData) {
        this(server, player, clientData, new PrimeBotConnection());
    }

    PrimeBotNetworkHandler(MinecraftServer server,
                           ServerPlayerEntity player,
                           ConnectedClientData clientData,
                           PrimeBotConnection connection) {
        super(server, connection, player, clientData);
        this.botConnection = connection;
    }

    public PrimeBotConnection getBotConnection() {
        return botConnection;
    }

    @Override
    public void sendPacket(Packet<?> packet) {
        captureVelocity(packet);
    }

    @Override
    public void send(Packet<?> packet, ChannelFutureListener listener) {
        captureVelocity(packet);
    }

    private void captureVelocity(Packet<?> packet) {
        if (packet instanceof EntityVelocityUpdateS2CPacket update
                && update.getEntityId() == player.getId()) {
            pendingVelocity = update.getVelocity();
        }
    }

    public Vec3d consumePendingVelocity() {
        Vec3d velocity = pendingVelocity;
        pendingVelocity = null;
        return velocity;
    }

    public void clearPendingVelocity() {
        pendingVelocity = null;
    }

    @Override
    public void disconnect(Text reason) {
    }

    @Override
    public void disconnect(DisconnectionInfo info) {
    }

    @Override
    public void tick() {
    }

    @Override
    public void tickLoading() {
    }

    @Override
    public boolean canInteractWithGame() {
        return true;
    }
}
