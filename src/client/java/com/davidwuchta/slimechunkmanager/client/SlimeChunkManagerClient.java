package com.davidwuchta.slimechunkmanager.client;

import com.davidwuchta.slimechunkmanager.SlimeChunkManager;
import com.davidwuchta.slimechunkmanager.network.SyncSeedPayload;
import com.davidwuchta.slimechunkmanager.network.ToggleChunkPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class SlimeChunkManagerClient implements ClientModInitializer {

	public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
			SlimeChunkManager.id("slimechunkmanager_category")
	);

	public static KeyMapping toggleOverlay;
	public static KeyMapping toggleSlimechunk;

	public static boolean isOverlayActive = false;

	public static long serverSeed = 0L;
	public static boolean hasSeed = false;

	@SuppressWarnings("IntegerMultiplicationImplicitCastToLong")
	public static boolean isSlimeChunk(long seed, int chunkX, int chunkZ) {
		long magicNumber = seed +
				(long) (chunkX * chunkX * 4987142) +
				(long) (chunkX * 5947611) +
				(long) (chunkZ * chunkZ) * 4392871L +
				(long) (chunkZ * 389711) ^ 987234911L;

		java.util.Random rnd = new java.util.Random(magicNumber);
		return rnd.nextInt(10) == 0;
	}

	@Override
	public void onInitializeClient() {
		toggleOverlay = KeyMappingHelper.registerKeyMapping(
				new KeyMapping(
						"key.slimechunkmanager.toggle_overlay",
						InputConstants.KEY_J,
						CATEGORY
				)
		);
		toggleSlimechunk = KeyMappingHelper.registerKeyMapping(
				new KeyMapping(
						"key.slimechunkmanager.toggle_slimechunk",
						InputConstants.KEY_T,
						CATEGORY
				)
		);

		ClientPlayNetworking.registerGlobalReceiver(SyncSeedPayload.TYPE, (payload, context) ->
				context.client().execute(() -> {
					serverSeed = payload.seed();
					hasSeed = true;
				})
		);

		ClientPlayNetworking.registerGlobalReceiver(ToggleChunkPayload.TYPE, (payload, context) ->
				context.client().execute(() -> {
					if (context.client().getSingleplayerServer() != null) return;

					long chunkLong = payload.chunkLong();

					if (SlimeChunkManager.DISABLED_CHUNKS.contains(chunkLong)) {
						SlimeChunkManager.DISABLED_CHUNKS.remove(chunkLong);
					} else {
						SlimeChunkManager.DISABLED_CHUNKS.add(chunkLong);
					}
				})
		);

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (toggleOverlay.consumeClick()) {
				isOverlayActive = !isOverlayActive;
				if (client.player != null) {
					client.player.sendSystemMessage(Component.literal("Toggled Slime Manager Overlay: " + (isOverlayActive ? "ON" : "OFF")));
				}
			}
			while (toggleSlimechunk.consumeClick()) {
				if (client.player != null) {

					if (!hasSeed) {
						client.player.sendSystemMessage(Component.literal("Waiting for server seed..."));
						return;
					}

					int chunkX = client.player.getBlockX() >> 4;
					int chunkZ = client.player.getBlockZ() >> 4;

					if (isSlimeChunk(serverSeed, chunkX, chunkZ)) {
						long chunkLong = SlimeChunkManager.getChunkLong(chunkX, chunkZ);
						ClientPlayNetworking.send(new ToggleChunkPayload(chunkLong));
					} else {
						client.player.sendSystemMessage(Component.literal("You are not inside a slime chunk!"));
					}
				}
			}
		});

		LevelRenderEvents.AFTER_SOLID_FEATURES.register(context -> {
			if (!isOverlayActive || !hasSeed) return;

			var level = Minecraft.getInstance().level;
			if (level == null) return;

			var camera = context.levelState().cameraRenderState.pos;

			int radius = 5; // Expand back out to 5 chunks now that it works
			int playerChunkX = ((int) camera.x) >> 4;
			int playerChunkZ = ((int) camera.z) >> 4;

			for (int x = playerChunkX - radius; x <= playerChunkX + radius; x++) {
				for (int z = playerChunkZ - radius; z <= playerChunkZ + radius; z++) {

					if (isSlimeChunk(serverSeed, x, z)) {
						double epsilon = 0.005; // Tiny Offset to prevent Z-Fighting
						double minX = (x * 16.0) + epsilon;
						double minZ = (z * 16.0) + epsilon;
						double maxX = ((x + 1) * 16.0) - epsilon;
						double maxZ = ((z + 1) * 16.0) - epsilon;

						double minY = level.getMinY();
						double maxY = level.getMaxY() + 1.0;

						long chunkLong = SlimeChunkManager.getChunkLong(x, z);
						boolean isToggled = SlimeChunkManager.DISABLED_CHUNKS.contains(chunkLong);

						int mainBorderColor = isToggled ? ARGB.color(255, 255, 0, 100) : ARGB.color(255, 0, 255, 0);
						int gridColor = isToggled ? ARGB.color(160, 200, 0, 100) : ARGB.color(160, 0, 200, 0);

						float thinWidth = 1.0F;

						AABB box = new AABB(minX, minY, minZ, maxX, maxY, maxZ);
						Gizmos.cuboid(box, GizmoStyle.stroke(mainBorderColor, 3.0F));

						for (int offset = 2; offset < 16; offset += 2) {
							Gizmos.line(new Vec3(minX + offset, minY, minZ), new Vec3(minX + offset, maxY, minZ), gridColor, thinWidth);
							Gizmos.line(new Vec3(minX + offset, minY, maxZ), new Vec3(minX + offset, maxY, maxZ), gridColor, thinWidth);

							Gizmos.line(new Vec3(minX, minY, minZ + offset), new Vec3(minX, maxY, minZ + offset), gridColor, thinWidth);
							Gizmos.line(new Vec3(maxX, minY, minZ + offset), new Vec3(maxX, maxY, minZ + offset), gridColor, thinWidth);
						}

						for (int y = (int) minY; y <= (int) maxY; y += 4) {
							Gizmos.line(new Vec3(minX, y, minZ), new Vec3(maxX, y, minZ), gridColor, thinWidth);
							Gizmos.line(new Vec3(minX, y, maxZ), new Vec3(maxX, y, maxZ), gridColor, thinWidth);
							Gizmos.line(new Vec3(minX, y, minZ), new Vec3(minX, y, maxZ), gridColor, thinWidth);
							Gizmos.line(new Vec3(maxX, y, minZ), new Vec3(maxX, y, maxZ), gridColor, thinWidth);
						}
					}
				}
			}
		});
	}
}
