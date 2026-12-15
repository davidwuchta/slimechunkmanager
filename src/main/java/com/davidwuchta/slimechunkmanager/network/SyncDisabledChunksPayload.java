package com.davidwuchta.slimechunkmanager.network;

import com.davidwuchta.slimechunkmanager.SlimeChunkManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;

public record SyncDisabledChunksPayload(List<Long> disabledChunks) implements CustomPacketPayload {
    public static final Type<SyncDisabledChunksPayload> TYPE = new Type<>(SlimeChunkManager.id("sync_disabled_chunks"));

    public static final StreamCodec<FriendlyByteBuf, SyncDisabledChunksPayload> CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.disabledChunks().size());
                for (long chunkLong : payload.disabledChunks()) {
                    buf.writeLong(chunkLong);
                }
            },
            buf -> {
                int size = buf.readVarInt();
                List<Long> chunks = new ArrayList<>(size);
                for (int i = 0; i < size; i++) {
                    chunks.add(buf.readLong());
                }
                return new SyncDisabledChunksPayload(chunks);
            }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}