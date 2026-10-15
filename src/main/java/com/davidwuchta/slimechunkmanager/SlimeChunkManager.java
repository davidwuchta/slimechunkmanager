package com.davidwuchta.slimechunkmanager;

import com.davidwuchta.slimechunkmanager.network.SyncSeedPayload;
import com.davidwuchta.slimechunkmanager.network.ToggleChunkPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.HashSet;
import java.util.Set;

public class SlimeChunkManager implements ModInitializer {
	public static final String MOD_ID = "slimechunkmanager";
	public static final Set<Long> DISABLED_CHUNKS = new HashSet<>();

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	public static long getChunkLong(int x, int z) {
		return ((long) x & 0xFFFFFFFFL) | (((long) z & 0xFFFFFFFFL) << 32);
	}

	@Override
	@SuppressWarnings("resource")
	public void onInitialize() {
		PayloadTypeRegistry.serverboundPlay().register(ToggleChunkPayload.TYPE, ToggleChunkPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(ToggleChunkPayload.TYPE, ToggleChunkPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(SyncSeedPayload.TYPE, SyncSeedPayload.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(ToggleChunkPayload.TYPE, (payload, context) ->
				context.server().execute(() -> {
					long chunkLong = payload.chunkLong();
					boolean wasDisabled = DISABLED_CHUNKS.contains(chunkLong);

					if (wasDisabled) {
						DISABLED_CHUNKS.remove(chunkLong);
					} else {
						DISABLED_CHUNKS.add(chunkLong);
					}

					context.player().sendSystemMessage(Component.literal(
							wasDisabled ? "Slime Chunk: ENABLED" : "Slime Chunk: DISABLED"
					));

					ServerPlayNetworking.send(context.player(), new ToggleChunkPayload(chunkLong));
				})
		);

		ServerPlayConnectionEvents.JOIN.register((_, sender, server) -> {
			long overworldSeed = server.overworld().getSeed();
			sender.sendPacket(new SyncSeedPayload(overworldSeed));
		});
	}
}
