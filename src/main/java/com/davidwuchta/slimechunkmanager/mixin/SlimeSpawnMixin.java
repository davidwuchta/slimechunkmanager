package com.davidwuchta.slimechunkmanager.mixin;

import com.davidwuchta.slimechunkmanager.SlimeChunkManager;
import com.davidwuchta.slimechunkmanager.config.SlimeChunkConfig;
import me.shedaniel.autoconfig.AutoConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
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
        if (level instanceof ServerLevelAccessor serverLevelAccessor
                && !serverLevelAccessor.getLevel().dimension().equals(Level.OVERWORLD)) {
            return;
        }

        long chunkLong = ChunkPos.pack(pos);
        if (!SlimeChunkManager.DISABLED_CHUNKS.contains(chunkLong)) {
            return;
        }

        SlimeChunkConfig config = AutoConfig.getConfigHolder(SlimeChunkConfig.class).getConfig();

        boolean isSwampSurface = pos.getY() > 50
                && pos.getY() < 70
                && level.getBiome(pos).is(BiomeTags.ALLOWS_SURFACE_SLIME_SPAWNS);

        if (isSwampSurface) {
            if (config.blockSwampSlimes) {
                cir.setReturnValue(false);
            }
            return;
        }

        if (pos.getY() <= config.maxBlockingHeight) {
            cir.setReturnValue(false);
        }
    }
}