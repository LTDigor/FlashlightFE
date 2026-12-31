package com.ltdigor.fluxflashlight.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.ltdigor.fluxflashlight.lighting.TransientLightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.PortalShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A lit portal frame is still an empty one. */
@Mixin(PortalShape.class)
abstract class PortalShapeMixin {
    @ModifyReturnValue(method = "isEmpty", at = @At("RETURN"))
    private static boolean fluxflashlight$carrierIsEmpty(boolean empty, BlockState state) {
        return empty || TransientLightBlock.isDryCarrier(state);
    }
}
