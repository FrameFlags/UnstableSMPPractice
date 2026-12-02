package com.frameflags.unstablesmppractice.primebot.net;

import net.minecraft.network.ClientConnection;
import net.minecraft.network.DisconnectionInfo;
import net.minecraft.network.NetworkSide;
import net.minecraft.network.listener.PacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.state.NetworkState;
import net.minecraft.text.Text;

import io.netty.channel.ChannelFutureListener;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketAddress;

public final class PrimeBotConnection extends ClientConnection {

    private static final Logger LOGGER = LoggerFactory.getLogger("primebot");

    private static final SocketAddress FAKE_ADDRESS =
            new InetSocketAddress(InetAddress.getLoopbackAddress(), 0);

    private final EmbeddedChannel embeddedChannel;
    private long discardedPackets;
    private boolean closed;

    public PrimeBotConnection() {
        super(NetworkSide.SERVERBOUND);

        try {
            EmbeddedChannel channel = new EmbeddedChannel();
            channel.pipeline().addLast("primebot_sink", this);
            channelActive(channel.pipeline().context(this));
            this.embeddedChannel = channel;
        } catch (Exception e) {
            throw new IllegalStateException(
                    "[PrimeBot] Failed to initialize bot connection channel", e);
        }
    }

    @Override
    public void send(Packet<?> packet) {
        discardedPackets++;
    }

    @Override
    public void send(Packet<?> packet, ChannelFutureListener listener) {
        discardedPackets++;
    }

    @Override
    public void send(Packet<?> packet, ChannelFutureListener listener, boolean flush) {
        discardedPackets++;
        drainChannel();
    }

    @Override
    public <T extends PacketListener> void transitionInbound(
            NetworkState<T> state, T listener) {
        super.transitionInbound(state, listener);
    }

    @Override
    public void transitionOutbound(NetworkState<?> state) {
        super.transitionOutbound(state);
    }

    @Override
    public void setInitialPacketListener(PacketListener listener) {
        // No-op
    }

    @Override
    public boolean isOpen() {
        return !closed && embeddedChannel.isOpen();
    }

    @Override
    public boolean isLocal() {
        return true;
    }

    @Override
    public SocketAddress getAddress() {
        return FAKE_ADDRESS;
    }

    @Override
    public void disconnect(Text reason) {
        // No-op: PrimeBotManager owns lifecycle
    }

    @Override
    public void disconnect(DisconnectionInfo info) {
        // No-op
    }

    @Override
    public void handleDisconnection() {
        // No-op
    }

    public void close() {
        if (closed) return;
        closed = true;
        try {
            drainChannel();
            embeddedChannel.close();
        } catch (Exception e) {
            LOGGER.warn("[PrimeBot] Error closing bot connection", e);
        }
    }

    public long getDiscardedPacketCount() {
        return discardedPackets;
    }

    private void drainChannel() {
        Object msg;
        while ((msg = embeddedChannel.readOutbound()) != null) {
            ReferenceCountUtil.release(msg);
            discardedPackets++;
        }
    }
}
