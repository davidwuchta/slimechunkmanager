package com.davidwuchta.slimechunkmanager;

import com.davidwuchta.slimechunkmanager.config.SlimeChunkConfig;
import com.davidwuchta.slimechunkmanager.network.*;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.autoconfig.serializer.GsonConfigSerializer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class SlimeChunkManager implements ModInitializer {
    public static final String MOD_ID = "slimechunkmanager";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static final Set<Long> DISABLED_CHUNKS = ConcurrentHashMap.newKeySet();

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    public static boolean isSlimeChunk(long seed, int chunkX, int chunkZ) {
        return WorldgenRandom.seedSlimeChunk(chunkX, chunkZ, seed, 987234911L).nextInt(10) == 0;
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
                LOGGER.error("Failed to load disabled slime chunks from {}", file, e);
            }
        }
    }

    public static void saveDisabledChunks(MinecraftServer server) {
        Path file = server.getWorldPath(LevelResource.ROOT).resolve("disabled_slime_chunks.json");

        try (Writer writer = Files.newBufferedWriter(file)) {
            GSON.toJson(DISABLED_CHUNKS, writer);
        } catch (Exception e) {
            LOGGER.error("Failed to save disabled slime chunks to {}", file, e);
        }
    }

    @Override
    public void onInitialize() {
        AutoConfig.register(SlimeChunkConfig.class, GsonConfigSerializer::new);

        PayloadTypeRegistry.serverboundPlay().register(ToggleChunkPayload.TYPE, ToggleChunkPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(ToggleChunkPayload.TYPE, ToggleChunkPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(RequestSeedPayload.TYPE, RequestSeedPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(SyncSeedPayload.TYPE, SyncSeedPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(SyncDisabledChunksPayload.TYPE, SyncDisabledChunksPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(SyncSettingsPayload.TYPE, SyncSettingsPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(SyncSettingsPayload.TYPE, SyncSettingsPayload.CODEC);

        ServerLifecycleEvents.SERVER_STARTED.register(SlimeChunkManager::loadDisabledChunks);

        ServerPlayNetworking.registerGlobalReceiver(RequestSeedPayload.TYPE, (_, context) ->
                context.server().execute(() -> {
                    long overworldSeed = context.server().overworld().getSeed();
                    SlimeChunkConfig config = AutoConfig.getConfigHolder(SlimeChunkConfig.class).getConfig();

                    ServerPlayNetworking.send(context.player(), new SyncSeedPayload(overworldSeed));
                    ServerPlayNetworking.send(context.player(), new SyncDisabledChunksPayload(new ArrayList<>(DISABLED_CHUNKS)));
                    ServerPlayNetworking.send(context.player(), new SyncSettingsPayload(config.blockSwampSlimes, config.maxBlockingHeight));
                })
        );

        ServerPlayNetworking.registerGlobalReceiver(SyncSettingsPayload.TYPE, (payload, context) ->
                context.server().execute(() -> {
                    var holder = AutoConfig.getConfigHolder(SlimeChunkConfig.class);
                    SlimeChunkConfig config = holder.getConfig();

                    boolean newBlockSwamp = payload.blockSwampSlimes();
                    int newMaxHeight = Math.clamp(payload.maxBlockingHeight(), -64, 320);

                    if (config.blockSwampSlimes == newBlockSwamp && config.maxBlockingHeight == newMaxHeight) {
                        return;
                    }

                    config.blockSwampSlimes = newBlockSwamp;
                    config.maxBlockingHeight = newMaxHeight;
                    holder.save();

                    SyncSettingsPayload updatePacket = new SyncSettingsPayload(newBlockSwamp, newMaxHeight);
                    for (var player : context.server().getPlayerList().getPlayers()) {
                        if (player != context.player() && ServerPlayNetworking.canSend(player, SyncSettingsPayload.TYPE)) {
                            ServerPlayNetworking.send(player, updatePacket);
                        }
                    }
                })
        );

        ServerPlayNetworking.registerGlobalReceiver(ToggleChunkPayload.TYPE, (payload, context) ->
                context.server().execute(() -> {
                    if (!context.player().level().dimension().equals(Level.OVERWORLD)) {
                        return;
                    }

                    long chunkLong = payload.chunkLong();
                    long overworldSeed = context.server().overworld().getSeed();
                    if (!isSlimeChunk(overworldSeed, ChunkPos.getX(chunkLong), ChunkPos.getZ(chunkLong))) {
                        return;
                    }

                    if (!DISABLED_CHUNKS.remove(chunkLong)) {
                        DISABLED_CHUNKS.add(chunkLong);
                    }

                    saveDisabledChunks(context.server());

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