package com.mite.visualcompat;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public final class CompatibilityRules {
    public static final String IRIS_VERSION = "1.11.7+mc26.3";
    public static final String SHADER_FILE = "Kappa_v5.3.zip";
    public static final String SHADER_ENTRY = "/shaders/world0/composite.fsh";
    public static final int SHADER_ZIP_SIZE = 3_872_527;
    public static final String SHADER_ZIP_HASH = "7748c7884d593fcebc23863bd4bad1fbae9fadb9cebc73165290d4705b89fe9d";
    public static final String TEXTURE_PACK = "file/Nanke-MITE-26.3-512x-local.zip";
    private static final String COMPOSITE_HASH = "dce0cf7a8429c1cda82e9e7850523c6b7b14701da95e36daaa0bfbc03768da69";
    private static final String ORIGINAL = "if (translucent && matID != 100){";
    private static final String REPLACEMENT = "if (translucent && matID >= 101 && matID <= 103){";
    private static final int CLEAR = 1;
    private static final int LOW = 2;
    private static final int HIGH = 4;
    private static final int OPAQUE = 8;

    private CompatibilityRules() {}

    public static boolean inspectTexture(String packId, String namespace, String path) {
        if (!TEXTURE_PACK.equals(packId) || !(namespace.equals("minecraft") || namespace.equals("mite"))
                || !path.startsWith("block/")) {
            return false;
        }
        String name = path.substring(6);
        return !name.contains("glass") && !name.contains("water") && !name.contains("lava")
                && !name.endsWith("_n") && !name.endsWith("_s") && !name.endsWith("_e");
    }

    public static int alphaKinds(int[] pixels) {
        int kinds = 0;
        for (int pixel : pixels) {
            int alpha = pixel >>> 24;
            kinds |= alpha == 0 ? CLEAR : alpha < 128 ? LOW : alpha < 255 ? HIGH : OPAQUE;
        }
        return kinds;
    }

    public static boolean isCutoutReference(int kinds) {
        return kinds == (CLEAR | OPAQUE);
    }

    public static boolean isTrustedReference(String packId) {
        return "vanilla".equals(packId) || "mite".equals(packId);
    }

    public static boolean hasCutoutRegression(int[] pixels) {
        int clear = 0;
        int opaque = 0;
        boolean partial = false;
        for (int pixel : pixels) {
            int alpha = pixel >>> 24;
            if (alpha == 0) clear++;
            else if (alpha == 255) opaque++;
            else partial = true;
        }
        // A stray endpoint pixel does not make a continuous-alpha sprite a cutout.
        int minimumEndpointPixels = Math.max(1, (pixels.length + 511) / 512);
        return partial && clear >= minimumEndpointPixels && opaque >= minimumEndpointPixels;
    }

    public static int cutoutArgb(int argb) {
        return (argb & 0x00ffffff) | ((argb & 0x80000000) == 0 ? 0 : 0xff000000);
    }

    public static final String GRASS_MAP_ENTRY = "/shaders/block.properties";
    public static final String GRASS_VERTEX_ENTRY = "/shaders/program/gbuffer/solid.vsh";
    public static final String GRASS_FRAGMENT_ENTRY = "/shaders/program/gbuffer/solid.fsh";
    private static final int GRASS_ID = 10990;

    public static String guardGrass(String path, String source) {
        if (source == null) return null;
        String expectedHash = switch (path) {
            case GRASS_MAP_ENTRY -> "857006d7814309442521b43acc0b23971fd9458c16184fe7f581e4a6320f4d8a";
            case GRASS_VERTEX_ENTRY -> "34d3a9182a4cc2142c96e210b42c345f0732c421e361b25efdba52a25217d155";
            case GRASS_FRAGMENT_ENTRY -> "ab7b270247e68f54099f17cdcd6c07575d96aeec394cb82f53f1ad647326023f";
            default -> "";
        };
        if (expectedHash.isEmpty() || !sha256(source.getBytes(java.nio.charset.StandardCharsets.UTF_8)).equals(expectedHash)) {
            return source;
        }
        return switch (path) {
            case GRASS_MAP_ENTRY -> source + "\r\nblock." + GRASS_ID + "=minecraft:grass_block\r\n";
            case GRASS_VERTEX_ENTRY -> source.replace("    flat out int matID;", "    flat out int matID;\r\n    flat out int miteGrassCutout;")
                    .replace("        matID  = 1;", "        matID  = 1;\r\n        miteGrassCutout = int(mc_Entity.x == " + GRASS_ID + ");");
            case GRASS_FRAGMENT_ENTRY -> source.replace("flat in int matID;", "flat in int matID;\r\nflat in int miteGrassCutout;")
                    .replace("            if (sceneColor.a<0.1) discard;",
                            "            #ifdef gTERRAIN\r\n"
                          + "            if (sceneColor.a < (miteGrassCutout != 0 ? 0.5 : 0.1)) discard;\r\n"
                          + "            #else\r\n            if (sceneColor.a<0.1) discard;\r\n            #endif");
            default -> source;
        };
    }

    public static String guardComposite(String source) {
        int index = source.indexOf(ORIGINAL);
        if (index < 0 || index != source.lastIndexOf(ORIGINAL)
                || !sha256(source.getBytes(java.nio.charset.StandardCharsets.UTF_8)).equals(COMPOSITE_HASH)) {
            return source;
        }
        return source.substring(0, index) + REPLACEMENT + source.substring(index + ORIGINAL.length());
    }

    public static String sha256(byte[] bytes) {
        return HexFormat.of().formatHex(digest().digest(bytes));
    }

    public static boolean verifiedShaderPath(Path entry) throws IOException {
        if (!"jar".equals(entry.getFileSystem().provider().getScheme())) return false;
        String uri = entry.toUri().getRawSchemeSpecificPart();
        int separator = uri.lastIndexOf("!/");
        if (separator < 0 || !uri.startsWith("file:")) return false;
        Path archive = Path.of(URI.create(uri.substring(0, separator)));
        if (!SHADER_FILE.equals(archive.getFileName().toString()) || Files.size(archive) != SHADER_ZIP_SIZE) return false;
        try (var input = Files.newInputStream(archive)) {
            return matchesShaderArchive(input);
        }
    }

    public static boolean matchesShaderArchive(InputStream input) throws IOException {
        byte[] bytes = input.readNBytes(SHADER_ZIP_SIZE + 1);
        return bytes.length == SHADER_ZIP_SIZE && sha256(bytes).equals(SHADER_ZIP_HASH);
    }

    private static MessageDigest digest() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }
}
