package com.mite.visualcompat.mixin;

import com.mite.visualcompat.CompatibilityRules;
import java.util.List;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

public final class CompatMixinPlugin implements IMixinConfigPlugin {
    @Override public boolean shouldApplyMixin(String targetClass, String mixinClass) {
        if (!mixinClass.endsWith(".KappaIncludeMixin") && !mixinClass.endsWith(".KappaGrassIdMixin")) {
            return true;
        }
        return FabricLoader.getInstance().getModContainer("iris").map(iris -> {
            String version = iris.getMetadata().getVersion().getFriendlyString();
            boolean compatible = CompatibilityRules.IRIS_VERSION.equals(version);
            if (!compatible) {
                LoggerFactory.getLogger("MITE Visual Compat").info("Skipped Kappa hook on Iris {}", version);
            }
            return compatible;
        }).orElse(false);
    }

    @Override public void onLoad(String pkg) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override public List<String> getMixins() { return null; }
    @Override public void acceptTargets(Set<String> own, Set<String> others) {}
    @Override public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
    @Override public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
}
