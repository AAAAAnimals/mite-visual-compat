package com.mite.visualcompat.mixin;

import com.mite.visualcompat.CompatibilityRules;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.atlas.SpriteResourceLoader;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(SpriteResourceLoader.class)
public interface NankeSpriteMixin {
    @Redirect(method = "lambda$create$0", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/platform/NativeImage;read(Ljava/io/InputStream;)Lcom/mojang/blaze3d/platform/NativeImage;"))
    private static NativeImage miteVisualCompat$readSprite(InputStream input, Set<?> sections,
                                                           Identifier sprite, Resource resource) throws IOException {
        NativeImage image = NativeImage.read(input);
        if (!CompatibilityRules.inspectTexture(resource.sourcePackId(), sprite.getNamespace(), sprite.getPath())
                || image.getWidth() != image.getHeight() || image.getWidth() > 1024) {
            return image;
        }

        Logger logger = LoggerFactory.getLogger("MITE Visual Compat");
        Resource reference = null;
        try {
            if (resource.metadata().getSection(AnimationMetadataSection.TYPE).isPresent()
                    || !CompatibilityRules.hasCutoutRegression(image.getPixels())) {
                return image;
            }
            List<Resource> stack = Minecraft.getInstance().getResourceManager()
                    .getResourceStack(sprite.withPrefix("textures/").withSuffix(".png"));
            for (Resource candidate : stack.reversed()) {
                if (CompatibilityRules.isTrustedReference(candidate.sourcePackId())) {
                    reference = candidate;
                    break;
                }
            }
            if (reference == null || reference.metadata().getSection(AnimationMetadataSection.TYPE).isPresent()) {
                return image;
            }
            try (InputStream original = reference.open(); NativeImage base = NativeImage.read(original)) {
                if (base.getWidth() != base.getHeight() || base.getWidth() > 128
                        || !CompatibilityRules.isCutoutReference(CompatibilityRules.alphaKinds(base.getPixels()))) {
                    return image;
                }
            }
        } catch (IOException | RuntimeException e) {
            logger.warn("Skipped Nanke cutout for {}: cannot verify reference", sprite, e);
            return image;
        }
        int changed = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int original = image.getPixel(x, y);
                int cutout = CompatibilityRules.cutoutArgb(original);
                if (cutout != original) {
                    image.setPixel(x, y, cutout);
                    changed++;
                }
            }
        }
        logger.info("Applied Nanke cutout to {} (reference: {}, {} intermediate alpha pixels)",
                sprite, reference.sourcePackId(), changed);
        return image;
    }
}
