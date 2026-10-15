package com.davidwuchta.slimechunkmanager.network;

import com.davidwuchta.slimechunkmanager.SlimeChunkManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record SyncSeedPayload(long seed) implements CustomPacketPayload {
    public static final Type<SyncSeedPayload> TYPE = new Type<>(SlimeChunkManager.id("sync_seed"));

    public static final StreamCodec<FriendlyByteBuf, SyncSeedPayload> CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeLong(payload.seed()),
            buf -> new SyncSeedPayload(buf.readLong())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
