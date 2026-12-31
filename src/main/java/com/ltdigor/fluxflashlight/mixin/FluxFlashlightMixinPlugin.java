package com.ltdigor.fluxflashlight.mixin;

import com.ltdigor.fluxflashlight.compat.IrisCompatibility;
import com.mojang.logging.LogUtils;
import java.io.InputStream;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Avoids resolving the Curios event target when Curios is not installed. */
public final class FluxFlashlightMixinPlugin implements IMixinConfigPlugin {
    private final Function<String, InputStream> resources;
    private Boolean irisSupported;

    public FluxFlashlightMixinPlugin() {
        this(path -> FluxFlashlightMixinPlugin.class.getClassLoader().getResourceAsStream(path));
    }

    public FluxFlashlightMixinPlugin(Function<String, InputStream> resources) {
        this.resources = resources;
    }

    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1).startsWith("Iris")) {
            return irisSupported();
        }
        return !mixinClassName.endsWith("CuriosCommonEventsMixin") || curiosPresent();
    }

    /** All three Iris mixins go together: the shader spotlight needs each of them. */
    private boolean irisSupported() {
        if (irisSupported == null) {
            var problems = IrisCompatibility.problems(resources);
            irisSupported = problems.isPresent() && problems.get().isEmpty();
            if (problems.isPresent() && !irisSupported) {
                LogUtils.getLogger().warn("This Iris version is not supported by the flashlight shader spotlight; "
                    + "using regular light instead: {}", String.join(", ", problems.get()));
            }
        }
        return irisSupported;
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
