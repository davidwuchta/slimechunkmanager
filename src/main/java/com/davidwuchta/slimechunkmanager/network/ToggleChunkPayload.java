package com.davidwuchta.slimechunkmanager.network;

import com.davidwuchta.slimechunkmanager.SlimeChunkManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ToggleChunkPayload(long chunkLong) implements CustomPacketPayload {
    public static final Type<ToggleChunkPayload> TYPE = new Type<>(SlimeChunkManager.id("toggle_chunk"));

    public static final StreamCodec<FriendlyByteBuf, ToggleChunkPayload> CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeLong(payload.chunkLong()),
            buf -> new ToggleChunkPayload(buf.readLong())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
