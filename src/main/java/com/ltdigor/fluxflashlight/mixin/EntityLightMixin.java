package com.ltdigor.fluxflashlight.mixin;

import com.ltdigor.fluxflashlight.client.SmoothBeam;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
public abstract class EntityLightMixin {
    @Inject(method = "getPackedLightCoords", at = @At("RETURN"), cancellable = true)
    private void fluxflashlight$beam(Entity entity, float partialTick, CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(SmoothBeam.entityLight(entity, cir.getReturnValueI()));
    }
}
