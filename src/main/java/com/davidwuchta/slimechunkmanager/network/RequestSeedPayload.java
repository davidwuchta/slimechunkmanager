package com.davidwuchta.slimechunkmanager.network;

import com.davidwuchta.slimechunkmanager.SlimeChunkManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record RequestSeedPayload() implements CustomPacketPayload {
    public static final Type<RequestSeedPayload> TYPE = new Type<>(SlimeChunkManager.id("request_seed"));

    public static final StreamCodec<FriendlyByteBuf, RequestSeedPayload> CODEC = StreamCodec.unit(new RequestSeedPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
