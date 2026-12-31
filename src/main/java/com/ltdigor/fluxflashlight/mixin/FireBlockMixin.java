package com.ltdigor.fluxflashlight.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.ltdigor.fluxflashlight.lighting.TransientLightBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.FireBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Fire keeps spreading through lit cells. */
@Mixin(FireBlock.class)
abstract class FireBlockMixin {
    @WrapOperation(method = "getIgniteOdds(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)I",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/LevelReader;isEmptyBlock(Lnet/minecraft/core/BlockPos;)Z"))
    private boolean fluxflashlight$carrierIsEmpty(LevelReader level, BlockPos pos, Operation<Boolean> original) {
        return TransientLightBlock.isDryCarrier(level.getBlockState(pos)) || original.call(level, pos);
    }
}
