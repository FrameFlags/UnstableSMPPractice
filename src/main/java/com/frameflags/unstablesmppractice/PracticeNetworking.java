package com.frameflags.unstablesmppractice;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Client/server messages. The server owns the session; the client only displays it. */
public final class PracticeNetworking {
    private PracticeNetworking() {
    }

    /** Sent by the level-select screen after the player picks a level and a kit. */
    public record StartLevelPayload(int levelId, String kitId) implements CustomPayload {
        public static final Id<StartLevelPayload> ID =
                new Id<>(Identifier.of(UnstableSMPPractice.MOD_ID, "start_level"));
        public static final StreamCodec<PacketByteBuf, StartLevelPayload> CODEC = new StreamCodec<>() {
            @Override
            public StartLevelPayload decode(PacketByteBuf buf) {
                return new StartLevelPayload(buf.readInt(), buf.readString(64));
            }

            @Override
            public void encode(PacketByteBuf buf, StartLevelPayload payload) {
                buf.writeInt(payload.levelId);
                buf.writeString(payload.kitId);
            }
        };

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    /** Sent when every tracked soldier is dead. */
    public record WinPayload(int levelId, int ticks) implements CustomPayload {
        public static final Id<WinPayload> ID =
                new Id<>(Identifier.of(UnstableSMPPractice.MOD_ID, "win"));
        public static final StreamCodec<PacketByteBuf, WinPayload> CODEC = new StreamCodec<>() {
            @Override
            public WinPayload decode(PacketByteBuf buf) {
                return new WinPayload(buf.readInt(), buf.readInt());
            }

            @Override
            public void encode(PacketByteBuf buf, WinPayload payload) {
                buf.writeInt(payload.levelId);
                buf.writeInt(payload.ticks);
            }
        };

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    public static void register() {
        PayloadTypeRegistry.playC2S().register(StartLevelPayload.ID, StartLevelPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(WinPayload.ID, WinPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(StartLevelPayload.ID, (payload, context) ->
                context.server().execute(() ->
                        PracticeSession.start(context.player(), payload.levelId(), payload.kitId())));
    }
}
