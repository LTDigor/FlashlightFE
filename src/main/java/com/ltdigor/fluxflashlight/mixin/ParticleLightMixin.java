package com.ltdigor.fluxflashlight.mixin;

import com.ltdigor.fluxflashlight.client.SmoothBeam;
import net.minecraft.client.particle.Particle;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Particle.class)
public abstract class ParticleLightMixin {
    @Shadow protected double x;
    @Shadow protected double y;
    @Shadow protected double z;

    @Inject(method = "getLightColor", at = @At("RETURN"), cancellable = true)
    private void fluxflashlight$beam(float partialTick, CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(SmoothBeam.boxLight(new AABB(x, y, z, x, y, z), cir.getReturnValueI()));
    }
}
