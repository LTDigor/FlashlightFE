package com.ltdigor.fluxflashlight.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.ltdigor.fluxflashlight.lighting.TransientLightBlock;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Flint and steel, fire charges and dispensers treat a lit cell as the air it replaced. */
@Mixin(BaseFireBlock.class)
abstract class BaseFireBlockMixin {
    @WrapOperation(method = "canBePlacedAt",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;isAir()Z"))
    private static boolean fluxflashlight$carrierIsAir(BlockState state, Operation<Boolean> original) {
        return TransientLightBlock.isDryCarrier(state) || original.call(state);
    }
}
