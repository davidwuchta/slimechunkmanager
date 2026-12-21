package com.davidwuchta.slimechunkmanager.client;

import com.davidwuchta.slimechunkmanager.SlimeChunkManager;
import com.davidwuchta.slimechunkmanager.config.SlimeChunkConfig;
import com.davidwuchta.slimechunkmanager.network.*;
import com.mojang.blaze3d.platform.InputConstants;
import it.unimi.dsi.fastutil.longs.Long2BooleanOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import me.shedaniel.autoconfig.AutoConfig;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingContext;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoProperties;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

public class SlimeChunkManagerClient implements ClientModInitializer {

    public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
            SlimeChunkManager.id("slimechunkmanager_category")
    );
    private static final Long2BooleanOpenHashMap SLIME_CHUNK_CACHE = new Long2BooleanOpenHashMap();
    private static final Long2IntOpenHashMap PENDING_TOGGLES = new Long2IntOpenHashMap();
    public static KeyMapping toggleOverlay;
    public static KeyMapping toggleSlimechunk;
    public static boolean isOverlayActive = false;
    public static long serverSeed = 0L;
    public static boolean hasSeed = false;
    private static boolean isRestoringLocalSettings = false;
    private static boolean hasSavedLocalSettings = false;
    private static boolean savedLocalBlockSwampSlimes = true;
    private static int savedLocalMaxBlockingHeight = 40;

    private static boolean isSlimeChunkCached(int chunkX, int chunkZ) {
        long key = ChunkPos.pack(chunkX, chunkZ);
        if (SLIME_CHUNK_CACHE.containsKey(key)) {
            return SLIME_CHUNK_CACHE.get(key);
        }
        boolean result = SlimeChunkManager.isSlimeChunk(serverSeed, chunkX, chunkZ);
        SLIME_CHUNK_CACHE.put(key, result);
        return result;
    }

    @Override
    public void onInitializeClient() {
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            hasSeed = false;
            serverSeed = 0L;
            SLIME_CHUNK_CACHE.clear();
            PENDING_TOGGLES.clear();
            SlimeChunkManager.DISABLED_CHUNKS.clear();

            if (hasSavedLocalSettings) {
                var holder = AutoConfig.getConfigHolder(SlimeChunkConfig.class);
                SlimeChunkConfig config = holder.getConfig();
                config.blockSwampSlimes = savedLocalBlockSwampSlimes;
                config.maxBlockingHeight = savedLocalMaxBlockingHeight;
                hasSavedLocalSettings = false;
                isRestoringLocalSettings = true;
                try {
                    holder.save();
                } finally {
                    isRestoringLocalSettings = false;
                }
            }
        });

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            if (ClientPlayNetworking.canSend(RequestSeedPayload.TYPE)) {
                ClientPlayNetworking.send(new RequestSeedPayload());
            }
        });

        AutoConfig.getConfigHolder(SlimeChunkConfig.class).registerSaveListener((holder, config) -> {
            if (isRestoringLocalSettings) {
                return InteractionResult.SUCCESS;
            }
            Minecraft client = Minecraft.getInstance();
            if (client.getSingleplayerServer() == null && ClientPlayNetworking.canSend(SyncSettingsPayload.TYPE)) {
                ClientPlayNetworking.send(new SyncSettingsPayload(config.blockSwampSlimes, config.maxBlockingHeight));
            }
            return InteractionResult.SUCCESS;
        });

        toggleOverlay = KeyMappingHelper.registerKeyMapping(
                new KeyMapping(
                        "key.slimechunkmanager.toggle_overlay",
                        InputConstants.KEY_J,
                        CATEGORY
                ),
                KeyMappingContext.IN_GAME
        );
        toggleSlimechunk = KeyMappingHelper.registerKeyMapping(
                new KeyMapping(
                        "key.slimechunkmanager.toggle_slimechunk",
                        InputConstants.KEY_Y,
                        CATEGORY
                ),
                KeyMappingContext.IN_GAME
        );

        ClientPlayNetworking.registerGlobalReceiver(SyncSeedPayload.TYPE, (payload, context) ->
                context.client().execute(() -> {
                    serverSeed = payload.seed();
                    hasSeed = true;
                    SLIME_CHUNK_CACHE.clear();
                })
        );

        ClientPlayNetworking.registerGlobalReceiver(SyncDisabledChunksPayload.TYPE, (payload, context) ->
                context.client().execute(() -> {
                    if (context.client().getSingleplayerServer() != null) return;

                    SlimeChunkManager.DISABLED_CHUNKS.clear();
                    SlimeChunkManager.DISABLED_CHUNKS.addAll(payload.disabledChunks());
                })
        );

        ClientPlayNetworking.registerGlobalReceiver(SyncSettingsPayload.TYPE, (payload, context) ->
                context.client().execute(() -> {
                    if (context.client().getSingleplayerServer() != null) return;

                    SlimeChunkConfig config = AutoConfig.getConfigHolder(SlimeChunkConfig.class).getConfig();
                    if (!hasSavedLocalSettings) {
                        savedLocalBlockSwampSlimes = config.blockSwampSlimes;
                        savedLocalMaxBlockingHeight = config.maxBlockingHeight;
                        hasSavedLocalSettings = true;
                    }
                    config.blockSwampSlimes = payload.blockSwampSlimes();
                    config.maxBlockingHeight = payload.maxBlockingHeight();
                })
        );

        ClientPlayNetworking.registerGlobalReceiver(ToggleChunkPayload.TYPE, (payload, context) ->
                context.client().execute(() -> {
                    long chunkLong = payload.chunkLong();
                    boolean isNowEnabled;

                    if (context.client().getSingleplayerServer() == null) {
                        isNowEnabled = SlimeChunkManager.DISABLED_CHUNKS.remove(chunkLong);
                        if (!isNowEnabled) {
                            SlimeChunkManager.DISABLED_CHUNKS.add(chunkLong);
                        }
                    } else {
                        isNowEnabled = !SlimeChunkManager.DISABLED_CHUNKS.contains(chunkLong);
                    }

                    int pending = PENDING_TOGGLES.get(chunkLong);
                    if (pending > 0) {
                        if (pending == 1) {
                            PENDING_TOGGLES.remove(chunkLong);
                        } else {
                            PENDING_TOGGLES.put(chunkLong, pending - 1);
                        }

                        if (context.client().player != null) {
                            SlimeChunkConfig config = AutoConfig.getConfigHolder(SlimeChunkConfig.class).getConfig();
                            int color = (isNowEnabled ? config.enabledBorderColor : config.disabledBorderColor) & 0x00FFFFFF;

                            Component status = Component.translatable(
                                    isNowEnabled
                                            ? "message.slimechunkmanager.status_enabled"
                                            : "message.slimechunkmanager.status_disabled"
                            ).withStyle(style -> style.withColor(color));

                            context.client().player.sendOverlayMessage(
                                    Component.translatable("message.slimechunkmanager.chunk_status", status)
                            );
                        }
                    }
                })
        );

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleOverlay.consumeClick()) {
                isOverlayActive = !isOverlayActive;
                if (client.player != null) {
                    client.player.sendOverlayMessage(
                            Component.translatable(isOverlayActive
                                    ? "message.slimechunkmanager.overlay_on"
                                    : "message.slimechunkmanager.overlay_off")
                    );
                }
            }

            while (toggleSlimechunk.consumeClick()) {
                if (client.player == null || client.level == null) continue;

                if (!client.level.dimension().equals(Level.OVERWORLD)) {
                    client.player.sendOverlayMessage(
                            Component.translatable("message.slimechunkmanager.overworld_only")
                    );
                    continue;
                }

                if (!hasSeed) {
                    if (ClientPlayNetworking.canSend(RequestSeedPayload.TYPE)) {
                        ClientPlayNetworking.send(new RequestSeedPayload());
                        client.player.sendOverlayMessage(
                                Component.translatable("message.slimechunkmanager.requesting_seed")
                        );
                    } else {
                        client.player.sendOverlayMessage(
                                Component.translatable("message.slimechunkmanager.server_missing_mod")
                        );
                    }
                    continue;
                }

                Entity target = client.getCameraEntity() != null ? client.getCameraEntity() : client.player;
                int chunkX = target.getBlockX() >> 4;
                int chunkZ = target.getBlockZ() >> 4;

                if (isSlimeChunkCached(chunkX, chunkZ)) {
                    long chunkLong = ChunkPos.pack(chunkX, chunkZ);
                    PENDING_TOGGLES.addTo(chunkLong, 1);
                    ClientPlayNetworking.send(new ToggleChunkPayload(chunkLong));
                } else {
                    client.player.sendOverlayMessage(
                            Component.translatable("message.slimechunkmanager.not_slime_chunk")
                    );
                }
            }
        });

        LevelRenderEvents.AFTER_TRANSLUCENT_TERRAIN.register(context -> {
            if (!isOverlayActive || !hasSeed) return;

            var level = Minecraft.getInstance().level;
            if (level == null || !level.dimension().equals(Level.OVERWORLD)) return;

            var camera = context.levelState().cameraRenderState.pos;
            SlimeChunkConfig config = AutoConfig.getConfigHolder(SlimeChunkConfig.class).getConfig();
            int radius = config.renderDistance;

            Consumer<GizmoProperties> applyDepth = gizmo -> {
                if (config.renderThroughWalls) {
                    gizmo.setAlwaysOnTop();
                }
            };

            int cameraChunkX = Mth.floor(camera.x) >> 4;
            int cameraChunkZ = Mth.floor(camera.z) >> 4;

            double minY = level.getMinY();
            double maxY = level.getMaxY() + 1.0;
            float borderWidth = (float) config.borderWidth;
            float gridWidth = (float) config.gridWidth;
            double epsilon = 0.005;

            for (int x = cameraChunkX - radius; x <= cameraChunkX + radius; x++) {
                for (int z = cameraChunkZ - radius; z <= cameraChunkZ + radius; z++) {
                    if (!isSlimeChunkCached(x, z)) continue;

                    double minX = (x * 16.0) + epsilon;
                    double minZ = (z * 16.0) + epsilon;
                    double maxX = ((x + 1) * 16.0) - epsilon;
                    double maxZ = ((z + 1) * 16.0) - epsilon;

                    long chunkLong = ChunkPos.pack(x, z);
                    boolean isToggled = SlimeChunkManager.DISABLED_CHUNKS.contains(chunkLong);

                    int mainBorderColor = isToggled ? config.disabledBorderColor : config.enabledBorderColor;
                    int gridColor = isToggled ? config.disabledGridColor : config.enabledGridColor;

                    AABB box = new AABB(minX, minY, minZ, maxX, maxY, maxZ);
                    applyDepth.accept(Gizmos.cuboid(box, GizmoStyle.stroke(mainBorderColor, borderWidth)));

                    for (int offset = 2; offset < 16; offset += 2) {
                        applyDepth.accept(Gizmos.line(new Vec3(minX + offset, minY, minZ), new Vec3(minX + offset, maxY, minZ), gridColor, gridWidth));
                        applyDepth.accept(Gizmos.line(new Vec3(minX + offset, minY, maxZ), new Vec3(minX + offset, maxY, maxZ), gridColor, gridWidth));

                        applyDepth.accept(Gizmos.line(new Vec3(minX, minY, minZ + offset), new Vec3(minX, maxY, minZ + offset), gridColor, gridWidth));
                        applyDepth.accept(Gizmos.line(new Vec3(maxX, minY, minZ + offset), new Vec3(maxX, maxY, minZ + offset), gridColor, gridWidth));
                    }

                    for (int y = (int) minY; y <= (int) maxY; y += 4) {
                        applyDepth.accept(Gizmos.line(new Vec3(minX, y, minZ), new Vec3(maxX, y, minZ), gridColor, gridWidth));
                        applyDepth.accept(Gizmos.line(new Vec3(minX, y, maxZ), new Vec3(maxX, y, maxZ), gridColor, gridWidth));
                        applyDepth.accept(Gizmos.line(new Vec3(minX, y, minZ), new Vec3(minX, y, maxZ), gridColor, gridWidth));
                        applyDepth.accept(Gizmos.line(new Vec3(maxX, y, minZ), new Vec3(maxX, y, maxZ), gridColor, gridWidth));
                    }
                }
            }
        });
    }
}