package com.ltdigor.fluxflashlight.mixin;

import com.ltdigor.fluxflashlight.client.SmoothBeam;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.ShaderChunkRenderer", remap = false)
public abstract class SodiumChunkRendererMixin {
    @Inject(method = "begin", at = @At("TAIL"), require = 0)
    private void fluxflashlight$uniforms(@Coerce Object pass, CallbackInfo ci) {
        SmoothBeam.terrainBound();
    }
}
