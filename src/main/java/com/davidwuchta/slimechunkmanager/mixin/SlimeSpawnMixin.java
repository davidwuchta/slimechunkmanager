package com.davidwuchta.slimechunkmanager.mixin;

import com.davidwuchta.slimechunkmanager.SlimeChunkManager;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Slime.class)
public class SlimeSpawnMixin {

	@Inject(method = "checkSlimeSpawnRules", at = @At("HEAD"), cancellable = true)
	private static void blockDisabledSlimeSpawns(
			EntityType<Slime> type,
			LevelAccessor level,
			EntitySpawnReason spawnReason,
			BlockPos pos,
			RandomSource random,
			CallbackInfoReturnable<Boolean> cir
	) {
		int chunkX = pos.getX() >> 4;
		int chunkZ = pos.getZ() >> 4;
		long chunkLong = SlimeChunkManager.getChunkLong(chunkX, chunkZ);

		// If the chunk is in the disabled list, cancel the spawn immediately
		if (SlimeChunkManager.DISABLED_CHUNKS.contains(chunkLong)) {
			System.out.println("[SlimeManager] Intercepted and blocked slime spawn at chunk: " + chunkX + ", " + chunkZ);
			cir.setReturnValue(false);
		}
	}
}