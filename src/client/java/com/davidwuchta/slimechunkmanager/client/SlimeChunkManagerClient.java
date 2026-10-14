package com.davidwuchta.slimechunkmanager.client;

import com.davidwuchta.slimechunkmanager.SlimeChunkManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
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

	public static boolean isOverlayActive = false;

	@SuppressWarnings("IntegerMultiplicationImplicitCastToLong")
	public static boolean isSlimeChunk(long seed, int chunkX, int chunkZ) {
		// We MUST let the 32-bit integers overflow before casting to long,
		// otherwise the hash will not match Java Edition's generator!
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

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (toggleOverlay.consumeClick()) {
				isOverlayActive = !isOverlayActive;
				if (client.player != null) {
					client.player.sendSystemMessage(Component.literal("Slime Overlay: " + (isOverlayActive ? "ON" : "OFF")));
				}
			}
		});

		LevelRenderEvents.AFTER_SOLID_FEATURES.register(context -> {
			if (!isOverlayActive) return;

			// Safety check to fix the NullPointerException warning
			var level = Minecraft.getInstance().level;
			if (level == null) return;

			// long currentSeed = 204181705389567131L;

			var server = Minecraft.getInstance().getSingleplayerServer();
			if (server == null) return;
			long currentSeed = server.overworld().getSeed();

			var camera = context.levelState().cameraRenderState.pos;

			int radius = 5; // Expand back out to 5 chunks now that it works
			int playerChunkX = ((int) camera.x) >> 4;
			int playerChunkZ = ((int) camera.z) >> 4;

			for (int x = playerChunkX - radius; x <= playerChunkX + radius; x++) {
				for (int z = playerChunkZ - radius; z <= playerChunkZ + radius; z++) {

					// The actual slime chunk math is now active
					if (isSlimeChunk(currentSeed, x, z)) {
						double minX = x * 16.0;
						double minZ = z * 16.0;
						double maxX = minX + 16.0;
						double maxZ = minZ + 16.0;

						double minY = level.getMinY();
						double maxY = level.getMaxY() + 1.0;

						// Outer bounding box (Primary Green: solid and thick)
						int mainBorderColor = ARGB.color(255, 0, 255, 100);
						AABB box = new AABB(minX, minY, minZ, maxX, maxY, maxZ);
						Gizmos.cuboid(box, GizmoStyle.stroke(mainBorderColor, 3.0F));

						// Inner subdivision grid color (Translucent Teal/Cyan, thinner line)
						int gridColor = ARGB.color(160, 0, 200, 220);
						float thinWidth = 1.0F;

						for (int offset = 2; offset < 16; offset += 2) {
							Gizmos.line(new Vec3(minX + offset, minY, minZ), new Vec3(minX + offset, maxY, minZ), gridColor, thinWidth);
							Gizmos.line(new Vec3(minX + offset, minY, maxZ), new Vec3(minX + offset, maxY, maxZ), gridColor, thinWidth);

							Gizmos.line(new Vec3(minX, minY, minZ + offset), new Vec3(minX, maxY, minZ + offset), gridColor, thinWidth);
							Gizmos.line(new Vec3(maxX, minY, minZ + offset), new Vec3(maxX, maxY, minZ + offset), gridColor, thinWidth);
						}

						// Cleaned up the redundant cast warning here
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
