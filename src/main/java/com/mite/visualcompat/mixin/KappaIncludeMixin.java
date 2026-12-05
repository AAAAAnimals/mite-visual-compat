package com.mite.visualcompat.mixin;

import com.mite.visualcompat.CompatibilityRules;
import java.io.IOException;
import java.nio.file.Path;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.shaderpack.include.IncludeGraph", remap = false)
public abstract class KappaIncludeMixin {
    @Inject(method = "readFile(Ljava/nio/file/Path;)Ljava/lang/String;", at = @At("RETURN"), cancellable = true)
    private static void miteVisualCompat$readShader(Path path, CallbackInfoReturnable<String> result) {
        String entry = path.toAbsolutePath().normalize().toString();
        boolean composite = CompatibilityRules.SHADER_ENTRY.equals(entry);
        if (!composite && !CompatibilityRules.GRASS_VERTEX_ENTRY.equals(entry)
                && !CompatibilityRules.GRASS_FRAGMENT_ENTRY.equals(entry)) return;
        String original = result.getReturnValue();
        if (original == null) return;
        String patched = composite ? CompatibilityRules.guardComposite(original)
                : CompatibilityRules.guardGrass(entry, original);
        if (patched.equals(original)) return;
        try {
            if (!CompatibilityRules.verifiedShaderPath(path)) return;
            result.setReturnValue(patched);
            LoggerFactory.getLogger("MITE Visual Compat").info(composite
                    ? "Applied Kappa 5.3 Overworld refraction guard"
                    : "Applied Kappa 5.3 grass cutout shader: " + entry);
        } catch (IOException | IllegalArgumentException | SecurityException error) {
            LoggerFactory.getLogger("MITE Visual Compat").warn("Skipped Kappa patch: cannot verify archive", error);
        }
    }
}
