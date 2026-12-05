package com.mite.visualcompat.mixin;

import com.mite.visualcompat.CompatibilityRules;
import java.nio.file.Path;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.shaderpack.IdMap", remap = false)
public abstract class KappaGrassIdMixin {
    @Inject(method = "readProperties(Ljava/nio/file/Path;Ljava/lang/String;)Ljava/lang/String;", at = @At("RETURN"), cancellable = true)
    private static void miteVisualCompat$readBlockId(Path root, String name, CallbackInfoReturnable<String> result) {
        if (!"block.properties".equals(name)) return;
        String original = result.getReturnValue();
        String patched = CompatibilityRules.guardGrass(CompatibilityRules.GRASS_MAP_ENTRY, original);
        if (patched == null || patched.equals(original)) return;
        try {
            if (CompatibilityRules.verifiedShaderPath(root.resolve(name))) {
                result.setReturnValue(patched);
                org.slf4j.LoggerFactory.getLogger("MITE Visual Compat").info("Applied Kappa 5.3 grass block material mapping");
            }
        } catch (java.io.IOException | IllegalArgumentException | SecurityException error) {
            org.slf4j.LoggerFactory.getLogger("MITE Visual Compat").warn("Skipped Kappa grass mapping: cannot verify archive", error);
        }
    }
}
