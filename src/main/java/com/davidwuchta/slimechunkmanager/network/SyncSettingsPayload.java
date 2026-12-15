package com.davidwuchta.slimechunkmanager.network;

import com.davidwuchta.slimechunkmanager.SlimeChunkManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record SyncSettingsPayload(boolean blockSwampSlimes, int maxBlockingHeight) implements CustomPacketPayload {
    public static final Type<SyncSettingsPayload> TYPE = new Type<>(SlimeChunkManager.id("sync_settings"));

    public static final StreamCodec<FriendlyByteBuf, SyncSettingsPayload> CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeBoolean(payload.blockSwampSlimes());
                buf.writeVarInt(payload.maxBlockingHeight());
            },
            buf -> new SyncSettingsPayload(buf.readBoolean(), buf.readVarInt())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}