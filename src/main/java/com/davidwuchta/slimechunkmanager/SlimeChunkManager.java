package com.davidwuchta.slimechunkmanager;

import net.fabricmc.api.ModInitializer;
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
	public void onInitialize() {
		// Server-side initialization
	}
}