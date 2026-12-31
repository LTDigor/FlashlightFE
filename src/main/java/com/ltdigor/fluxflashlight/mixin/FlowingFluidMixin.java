package com.ltdigor.fluxflashlight.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.ltdigor.fluxflashlight.lighting.TransientLightBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FlowingFluid.class)
abstract class FlowingFluidMixin {
    @WrapOperation(
        method = "tick",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"
        )
    )
    private boolean fluxflashlight$preserveLightCarrier(
        Level level, BlockPos pos, BlockState replacement, int flags, Operation<Boolean> original
    ) {
        BlockState kept = TransientLightBlock.keepCarrierDuringFluidTick(level, pos, replacement);
        return kept != level.getBlockState(pos) && original.call(level, pos, kept, flags);
    }
}
