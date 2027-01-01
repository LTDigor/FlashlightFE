package com.ltdigor.fluxflashlight.mixin;

import com.ltdigor.fluxflashlight.client.SmoothBeam;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.gl.shader.ShaderLoader", remap = false)
public abstract class SodiumShaderLoaderMixin {
    @Inject(method = "getShaderSource", at = @At("RETURN"), cancellable = true, require = 0)
    private static void fluxflashlight$terrain(ResourceLocation name, CallbackInfoReturnable<String> cir) {
        cir.setReturnValue(SmoothBeam.patch(name, cir.getReturnValue()));
    }
}
