package com.mite.visualcompat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipFile;

public final class CompatibilityRulesTest {
    public static void main(String[] args) throws Exception {
        for (int alpha = 0; alpha < 256; alpha++) {
            int pixel = (alpha << 24) | 0x1234ab;
            int expected = (alpha < 128 ? 0 : 0xff000000) | 0x1234ab;
            check(CompatibilityRules.cutoutArgb(pixel) == expected, "pixel alpha " + alpha);
        }
        try (var nanke = new ZipFile(args[0]); var vanilla = new ZipFile(args[3]); var mite = new ZipFile(args[4])) {
            int matched = 0;
            for (var entry : nanke.stream().filter(e -> e.getName().endsWith(".png")).toList()) {
                String path = entry.getName();
                String[] parts = path.split("/", 4);
                if (parts.length != 4 || !parts[0].equals("assets") || !parts[2].equals("textures")) continue;
                String sprite = parts[3].substring(0, parts[3].length() - 4);
                if (candidate(nanke, vanilla, mite, parts[1], sprite)) {
                    System.out.println("CUTOUT " + parts[1] + ":" + sprite);
                    matched++;
                }
            }
            check(matched > 6, "batch detection beyond the specific reported blocks");
            for (String sprite : new String[]{"sugar_cane", "lily_pad", "vine", "oak_leaves", "short_grass",
                    "spruce_leaves", "wheat_stage2", "birch_sapling"}) {
                check(candidate(nanke, vanilla, mite, "minecraft", "block/" + sprite), "detected " + sprite);
            }
            check(candidate(nanke, vanilla, mite, "mite", "block/flower_rose"), "retains MITE rose repair");
            for (String sprite : new String[]{"block/water_still", "block/white_stained_glass", "block/glass",
                    "block/ice", "block/cobweb", "block/brewing_stand", "block/oak_leaves_n", "item/sugar_cane", "block/does_not_exist"}) {
                check(!candidate(nanke, vanilla, mite, "minecraft", sprite), "preserved " + sprite);
            }
            System.out.println("CUTOUT candidates: " + matched);
        }
        check(!CompatibilityRules.inspectTexture("vanilla", "minecraft", "block/sugar_cane"), "wrong pack");
        check(!CompatibilityRules.inspectTexture(CompatibilityRules.TEXTURE_PACK, "other", "block/sugar_cane"), "wrong namespace");
        check(!CompatibilityRules.isTrustedReference("file/unrelated.zip"), "untrusted lower resource");
        check(CompatibilityRules.isCutoutReference(CompatibilityRules.alphaKinds(new int[]{0, 0xff000000})), "binary cutout");
        check(!CompatibilityRules.isCutoutReference(CompatibilityRules.alphaKinds(new int[]{0, 0xff000000, 0x80000000})), "partial lower alpha");
        check(!CompatibilityRules.hasCutoutRegression(new int[]{0, 0x80000000}), "no opaque pixels");
        check(!CompatibilityRules.hasCutoutRegression(new int[]{0xff000000, 0x80000000}), "no clear pixels");
        int[] nearlyAllPartial = new int[1024];
        java.util.Arrays.fill(nearlyAllPartial, 0x80000000);
        nearlyAllPartial[0] = 0;
        nearlyAllPartial[1] = 0xff000000;
        check(!CompatibilityRules.hasCutoutRegression(nearlyAllPartial), "stray endpoint pixels");
        try (var input = Files.newInputStream(Path.of(args[1]))) {
            check(CompatibilityRules.matchesShaderArchive(input), "archive hash");
        }
        byte[] altered = Files.readAllBytes(Path.of(args[1]));
        altered[altered.length / 2] ^= 1;
        check(!CompatibilityRules.matchesShaderArchive(new java.io.ByteArrayInputStream(altered)), "modified archive");
        try (var original = new ZipFile(args[1]); var tested = new ZipFile(args[2])) {
            String path = CompatibilityRules.SHADER_ENTRY.substring(1);
            String source = read(original, path);
            String expected = read(tested, path);
            check(!source.equals(expected), "fixture has a diff");
            check(CompatibilityRules.guardComposite(source).equals(expected), "exact tested shader patch");
            check(CompatibilityRules.guardComposite(expected).equals(expected), "idempotent");
            String mismatch = source + "\n// unrelated edit";
            check(CompatibilityRules.guardComposite(mismatch).equals(mismatch), "modified source untouched");
            String nether = read(original, "shaders/world-1/composite.fsh");
            check(CompatibilityRules.guardComposite(nether).equals(nether), "Nether untouched");
            check(CompatibilityRules.guardGrass("/shaders/world-1/composite.fsh", nether).equals(nether), "unrelated shader untouched");
            for (String grassPath : new String[]{CompatibilityRules.GRASS_MAP_ENTRY, CompatibilityRules.GRASS_VERTEX_ENTRY,
                    CompatibilityRules.GRASS_FRAGMENT_ENTRY}) {
                String grassSource = read(original, grassPath.substring(1));
                String grassPatch = CompatibilityRules.guardGrass(grassPath, grassSource);
                check(!grassPatch.equals(grassSource), "grass patch applies to " + grassPath);
                check(CompatibilityRules.guardGrass(grassPath, grassPatch).equals(grassPatch), "grass patch is idempotent");
                String edited = grassSource + "\n";
                check(CompatibilityRules.guardGrass(grassPath, edited).equals(edited), "modified grass source untouched");
                if (grassPath.equals(CompatibilityRules.GRASS_MAP_ENTRY)) {
                    check(!grassSource.contains("block.10990=") && grassPatch.endsWith("block.10990=minecraft:grass_block\r\n"), "grass-only mapping");
                } else if (grassPath.equals(CompatibilityRules.GRASS_VERTEX_ENTRY)) {
                    check(grassPatch.contains("miteGrassCutout = int(mc_Entity.x == 10990);"), "vertex grass marker");
                } else {
                    check(grassPatch.contains("miteGrassCutout != 0 ? 0.5 : 0.1"), "scoped cutout threshold");
                    check(grassPatch.contains("if (sceneColor.a<0.1 && entityId != 1001) discard;"), "entity cutoff untouched");
                }
            }
        }
        System.out.println("PASS: alpha conversion, batch detection and exclusions, archive fingerprints, exact shader patch");
    }

    private static boolean candidate(ZipFile nanke, ZipFile vanilla, ZipFile mite, String namespace, String sprite)
            throws Exception {
        if (!CompatibilityRules.inspectTexture(CompatibilityRules.TEXTURE_PACK, namespace, sprite)) return false;
        String path = "assets/" + namespace + "/textures/" + sprite + ".png";
        ZipFile base = mite.getEntry(path) == null ? vanilla : mite;
        return CompatibilityRules.isCutoutReference(CompatibilityRules.alphaKinds(texturePixels(base, path, 128)))
                && CompatibilityRules.hasCutoutRegression(texturePixels(nanke, path, 1024));
    }

    private static int[] texturePixels(ZipFile zip, String path, int maxSize) throws Exception {
        var entry = zip.getEntry(path);
        if (entry == null) return new int[0];
        if (zip.getEntry(path + ".mcmeta") != null && read(zip, path + ".mcmeta").contains("\"animation\"")) return new int[0];
        try (var input = zip.getInputStream(entry)) {
            var image = javax.imageio.ImageIO.read(input);
            if (image.getWidth() != image.getHeight() || image.getWidth() > maxSize) return new int[0];
            int side = image.getWidth();
            return image.getRGB(0, 0, side, side, null, 0, side);
        }
    }

    private static String read(ZipFile zip, String path) throws Exception {
        try (var in = zip.getInputStream(zip.getEntry(path))) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
