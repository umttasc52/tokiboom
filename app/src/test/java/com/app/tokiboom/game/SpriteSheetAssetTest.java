package com.app.tokiboom.game;

import org.junit.Test;

import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public final class SpriteSheetAssetTest {
    private static final String[] REQUIRED_SPRITES = {
            "gem_amethyst", "gem_citrine", "gem_emerald", "gem_ruby", "gem_sapphire", "gem_topaz",
            "bomb_blue", "bomb_green", "bomb_orange", "bomb_purple", "bomb_red", "bomb_yellow",
            "color_bomb",
            "rocket_h_blue", "rocket_h_green", "rocket_h_orange", "rocket_h_purple",
            "rocket_h_red", "rocket_h_yellow",
            "rocket_v_blue", "rocket_v_green", "rocket_v_orange", "rocket_v_purple",
            "rocket_v_red", "rocket_v_yellow"
    };

    @Test
    public void atlasImageAndMetadataContainEveryValidSprite() throws Exception {
        File atlasFile = assetFile("game/atlas/tokiboom_game_atlas.webp");
        File metadataFile = assetFile("game/atlas/tokiboom_game_atlas.json");
        assertTrue("Bundled atlas image is missing: " + atlasFile, atlasFile.isFile());
        assertTrue("Bundled atlas metadata is missing: " + metadataFile, metadataFile.isFile());

        byte[] header = new byte[12];
        try (InputStream input = Files.newInputStream(atlasFile.toPath())) {
            assertEquals("The atlas image header is incomplete.", header.length, input.read(header));
        }
        assertEquals("RIFF", new String(header, 0, 4, StandardCharsets.ISO_8859_1));
        assertEquals("WEBP", new String(header, 8, 4, StandardCharsets.ISO_8859_1));

        String json = new String(Files.readAllBytes(metadataFile.toPath()), StandardCharsets.UTF_8);
        int imageWidth = readNumber(json, "image_width");
        int imageHeight = readNumber(json, "image_height");
        int spriteCount = readNumber(json, "sprite_count");
        assertTrue("Atlas width must be positive.", imageWidth > 0);
        assertTrue("Atlas height must be positive.", imageHeight > 0);
        assertEquals(REQUIRED_SPRITES.length, spriteCount);

        Pattern framePattern = Pattern.compile(
                "\"([a-z0-9_]+)\"\\s*:\\s*\\{\\s*\"x\"\\s*:\\s*(\\d+)\\s*,\\s*"
                        + "\"y\"\\s*:\\s*(\\d+)\\s*,\\s*\"w\"\\s*:\\s*(\\d+)\\s*,\\s*"
                        + "\"h\"\\s*:\\s*(\\d+)");
        Matcher matcher = framePattern.matcher(json);
        Set<String> actualSprites = new HashSet<>();
        while (matcher.find()) {
            String name = matcher.group(1);
            int x = Integer.parseInt(matcher.group(2));
            int y = Integer.parseInt(matcher.group(3));
            int width = Integer.parseInt(matcher.group(4));
            int height = Integer.parseInt(matcher.group(5));
            assertTrue("Invalid x coordinate for " + name, x >= 0);
            assertTrue("Invalid y coordinate for " + name, y >= 0);
            assertTrue("Invalid width for " + name, width > 0);
            assertTrue("Invalid height for " + name, height > 0);
            assertTrue("Sprite exceeds atlas width: " + name, (long) x + width <= imageWidth);
            assertTrue("Sprite exceeds atlas height: " + name, (long) y + height <= imageHeight);
            assertTrue("Duplicate sprite entry: " + name, actualSprites.add(name));
        }

        Set<String> expectedSprites = new HashSet<>(Arrays.asList(REQUIRED_SPRITES));
        assertEquals("Atlas frame keys do not match the gameplay code.", expectedSprites, actualSprites);
    }

    private static File assetFile(String relativePath) {
        File moduleRelative = new File("src/main/assets", relativePath);
        if (moduleRelative.isFile()) return moduleRelative;
        return new File("app/src/main/assets", relativePath);
    }

    private static int readNumber(String json, String key) {
        Matcher matcher = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*(\\d+)")
                .matcher(json);
        if (!matcher.find()) throw new AssertionError("Missing atlas metadata value: " + key);
        return Integer.parseInt(matcher.group(1));
    }
}
