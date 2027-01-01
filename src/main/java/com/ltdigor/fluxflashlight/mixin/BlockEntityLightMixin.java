package com.ltdigor.fluxflashlight.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.ltdigor.fluxflashlight.client.SmoothBeam;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockEntityRenderDispatcher.class)
public abstract class BlockEntityLightMixin {
    @WrapOperation(method = "setupAndRender", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/LevelRenderer;getLightColor(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;)I"))
    private static int fluxflashlight$beam(BlockAndTintGetter level, BlockPos pos, Operation<Integer> original) {
        return SmoothBeam.boxLight(new AABB(pos), original.call(level, pos));
    }
}
