package com.davidwuchta.slimechunkmanager;

import com.davidwuchta.slimechunkmanager.network.RequestSeedPayload;
import com.davidwuchta.slimechunkmanager.network.SyncSeedPayload;
import com.davidwuchta.slimechunkmanager.network.ToggleChunkPayload;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public class SlimeChunkManager implements ModInitializer {
	public static final String MOD_ID = "slimechunkmanager";
	public static final Set<Long> DISABLED_CHUNKS = new HashSet<>();

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	public static long getChunkLong(int x, int z) {
		return ((long) x & 0xFFFFFFFFL) | (((long) z & 0xFFFFFFFFL) << 32);
	}

	public static void loadDisabledChunks(MinecraftServer server) {
		DISABLED_CHUNKS.clear();
		Path file = server.getWorldPath(LevelResource.ROOT).resolve("disabled_slime_chunks.json");

		if (Files.exists(file)) {
			try (Reader reader = Files.newBufferedReader(file)) {
				Long[] chunks = GSON.fromJson(reader, Long[].class);
				if (chunks != null) {
					DISABLED_CHUNKS.addAll(Arrays.asList(chunks));
				}
			} catch (Exception e) {
				System.err.println("Failed to load disabled slime chunks!");
				e.printStackTrace();
			}
		}
	}

	public static void saveDisabledChunks(MinecraftServer server) {
		Path file = server.getWorldPath(LevelResource.ROOT).resolve("disabled_slime_chunks.json");

		try (Writer writer = Files.newBufferedWriter(file)) {
			GSON.toJson(DISABLED_CHUNKS, writer);
		} catch (Exception e) {
			System.err.println("Failed to save disabled slime chunks!");
			e.printStackTrace();
		}
	}

	@Override
	@SuppressWarnings("resource")
	public void onInitialize() {
		PayloadTypeRegistry.serverboundPlay().register(ToggleChunkPayload.TYPE, ToggleChunkPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(ToggleChunkPayload.TYPE, ToggleChunkPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(RequestSeedPayload.TYPE, RequestSeedPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(SyncSeedPayload.TYPE, SyncSeedPayload.CODEC);

		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			loadDisabledChunks(server);
		});

		ServerPlayNetworking.registerGlobalReceiver(RequestSeedPayload.TYPE, (_, context) -> {
			context.server().execute(() -> {
				long overworldSeed = context.server().overworld().getSeed();
				ServerPlayNetworking.send(context.player(), new SyncSeedPayload(overworldSeed));

				for (long chunkLong : DISABLED_CHUNKS) {
					ServerPlayNetworking.send(context.player(), new ToggleChunkPayload(chunkLong));
				}
			});
		});

		ServerPlayNetworking.registerGlobalReceiver(ToggleChunkPayload.TYPE, (payload, context) ->
			context.server().execute(() -> {
				long chunkLong = payload.chunkLong();
				boolean wasDisabled = DISABLED_CHUNKS.contains(chunkLong);

				if (wasDisabled) {
					DISABLED_CHUNKS.remove(chunkLong);
				} else {
					DISABLED_CHUNKS.add(chunkLong);
				}

				saveDisabledChunks(context.server());

				context.player().sendSystemMessage(Component.literal(
						wasDisabled ? "Slime Chunk: ENABLED" : "Slime Chunk: DISABLED"
				));

				ToggleChunkPayload updatePacket = new ToggleChunkPayload(chunkLong);
				for (var player : context.server().getPlayerList().getPlayers()) {
					if (ServerPlayNetworking.canSend(player, ToggleChunkPayload.TYPE)) {
						ServerPlayNetworking.send(player, updatePacket);
					}
				}
			})
		);
	}
}
