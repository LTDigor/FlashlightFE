package com.ltdigor.fluxflashlight;

import com.ltdigor.fluxflashlight.mixin.FluxFlashlightMixinPlugin;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OptionalShaderClassloadingTest {
    @Test void noIrisRuntimeLoadsModAndSkipsEveryIrisMixin() {
        assertThrows(ClassNotFoundException.class, () -> Class.forName("net.irisshaders.iris.Iris"));
        for (String name : new String[]{"IrisProgramSourceMixin", "IrisUniformsMixin", "IrisPipelineMixin"}) {
            assertFalse(new FluxFlashlightMixinPlugin().shouldApplyMixin("unused", "com.ltdigor.fluxflashlight.mixin." + name));
        }
        assertDoesNotThrow(() -> Class.forName("com.ltdigor.fluxflashlight.client.ShaderBeamBridge"));
        assertDoesNotThrow(() -> Class.forName("com.ltdigor.fluxflashlight.client.ComplementaryBeamPatch"));
    }
}
