package com.ltdigor.fluxflashlight.mixin;

import java.util.List;
import java.util.Set;
import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Avoids resolving the Curios event target when Curios is not installed. */
public final class FluxFlashlightMixinPlugin implements IMixinConfigPlugin {
    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1).startsWith("Iris")) {
            return FluxFlashlightMixinPlugin.class.getClassLoader()
                .getResource("net/irisshaders/iris/Iris.class") != null;
        }
        return !mixinClassName.endsWith("CuriosCommonEventsMixin") || curiosPresent();
    }

    /** Asks the mod list: loading the target class here would stop the mixin from applying to it. */
    private static boolean curiosPresent() {
        return LoadingModList.get().getModFileById("curios") != null;
    }

    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
    @Override public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
