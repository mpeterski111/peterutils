package com.peter.peterutils;

import com.google.gson.JsonParser;

import javax.imageio.ImageIO;
import java.awt.Font;
import java.nio.file.Files;
import java.nio.file.Path;

/** Decode the shipped assets; do not initialize Minecraft or create a window. */
public final class ResourceChecks {
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]);
        int images = 0;
        int json = 0;
        int fonts = 0;
        try (var paths = Files.walk(root)) {
            for (Path path : paths.filter(Files::isRegularFile).toList()) {
                String name = path.getFileName().toString();
                if (name.endsWith(".png")) {
                    var image = ImageIO.read(path.toFile());
                    if (image == null || image.getWidth() <= 0 || image.getHeight() <= 0) {
                        throw new AssertionError("Unreadable image " + path);
                    }
                    if (path.getParent().getFileName().toString().equals("capes")
                        && image.getWidth() != image.getHeight() * 2) {
                        throw new AssertionError("Cape must have a 2:1 aspect ratio: " + path);
                    }
                    images++;
                } else if (name.endsWith(".json")) {
                    try (var reader = Files.newBufferedReader(path)) {
                        var value = JsonParser.parseReader(reader);
                        if (value.isJsonNull()) throw new AssertionError("Empty JSON " + path);
                    }
                    json++;
                } else if (name.endsWith(".ttf")) {
                    try (var input = Files.newInputStream(path)) {
                        Font.createFont(Font.TRUETYPE_FONT, input);
                    }
                    fonts++;
                }
            }
        }
        if (images == 0 || json == 0 || fonts == 0) throw new AssertionError("Missing packaged resources");
        System.out.println("Decoded " + images + " images, " + json + " JSON resources and " + fonts + " font.");
    }
}
