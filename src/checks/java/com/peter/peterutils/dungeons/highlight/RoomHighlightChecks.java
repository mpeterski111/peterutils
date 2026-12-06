package com.peter.peterutils.dungeons.highlight;

import java.io.IOException;
import java.nio.file.Files;

public final class RoomHighlightChecks {
    public static void main(String[] args) throws IOException {
        var original = HighlightGeometry.Bounds.block(-183, 71, -179);
        var firstRun = new HighlightGeometry.Frame(-200, -200, 0);
        var saved = firstRun.local(original);
        check(original.containsCamera(-182.5, 71.5, -178.5), "hide a highlight surrounding the camera");
        check(original.containsCamera(-183.02, 71.5, -178.5), "hide just before the near plane enters the fill");
        check(!original.containsCamera(-184, 71.5, -178.5), "restore the highlight after leaving it");
        var oldMarker = new HighlightStore.Marker(saved, 0xFF55FFFF, true, "Filled", 2);
        var appearance = new HighlightStore.Settings();
        appearance.opacity = 10;
        check((appearance.fillColor(oldMarker) >>> 24) == 26, "existing opaque markers use the new live opacity");
        appearance.style = "Outline";
        check(!appearance.drawFill() && appearance.drawOutline(), "old filled markers immediately switch to Outline");
        appearance.style = "Both";
        check(appearance.drawFill() && appearance.drawOutline(), "Both enables both passes without keeping an old fill");
        appearance.opacity = 0;
        check(!appearance.drawFill() && appearance.drawOutline(), "zero opacity hides the fill and preserves outlines");
        check(appearance.hideInside, "hiding highlights while inside is enabled for existing configurations");
        checkProcSequence();
        for (int rotation = 0; rotation < 4; rotation++) {
            var nextRun = new HighlightGeometry.Frame(-72, -104, rotation);
            var placed = nextRun.world(saved);
            check(nextRun.local(placed).equals(saved), "local marker survives translated, rotated rooms");
            check(placed.maxX() - placed.minX() == 1 && placed.maxZ() - placed.minZ() == 1,
                "rotating blocks does not shift or stretch their boxes");
            check(placed.minY() == 71 && placed.maxY() == 72, "room rotation preserves height");
            check(placed.minX() == Math.floor(placed.minX()) && placed.minZ() == Math.floor(placed.minZ()),
                "block-centre pivot never leaves a half-block offset");
        }
        var stairs = HighlightRooms.roomByCore(157642096);
        check(stairs != null && stairs.name().equals("Stairs") && stairs.tiles() == 4,
            "Stairs is detected as a complete four-tile room");
        check(HighlightRooms.roomByCore(-2033694003).equals(stairs), "all Stairs cores share one room identity");
        check(HighlightRooms.Cell.at(-200, -200).equals(new HighlightRooms.Cell(0, 0)), "negative grid origin");
        check(HighlightRooms.Cell.at(-8.01, -8.01).equals(new HighlightRooms.Cell(5, 5)), "last room boundary");
        check(!HighlightRooms.Cell.at(-8, -8).inGrid(), "boss area is outside the normal room grid");
        check("F7".equals(HighlightRooms.floorFrom("§7The Catacombs §c(F7)")), "normal boss floor");
        check("M7".equals(HighlightRooms.floorFrom("The Catacombs (M7)")), "master boss floor");
        check(HighlightRooms.floorFrom("The Catacombs (M7) Queue") == null, "queue lobby cannot receive boss markers");
        check(HighlightRooms.isRunEntry("[MVP+] FnLover entered The Catacombs, Floor VII!"), "a new run clears cached room placement");
        check(!HighlightRooms.isRunEntry("Party > FnLover: entered The Catacombs, Floor VII!"), "party chat cannot reset room detection");
        var context = new HighlightRooms.Context("room:Stairs", "Stairs", firstRun,
            java.util.Set.of(new HighlightRooms.Cell(0, 0), new HighlightRooms.Cell(1, 0),
                new HighlightRooms.Cell(0, 1), new HighlightRooms.Cell(1, 1)), null);
        check(context.contains(-150, 70, -150) && !context.contains(-100, 70, -100),
            "markers are visible inside the whole multi-tile room, never a neighboring room");

        var directory = Files.createTempDirectory("peterutils-room-highlight-check-");
        var path = directory.resolve("highlights.json");
        var dungeonPath = directory.resolve("dungeon-highlights.json");
        var brokenParent = directory.resolve("blocked");
        try {
            var store = new HighlightStore(path);
            var marker = new HighlightStore.Marker(saved, 0x5955FFFF, true, "Filled", 2);
            store.transaction(() -> {
                check(store.add("room:Stairs", marker), "add room marker");
                check(!store.add("room:Stairs", marker), "duplicate positions are not saved twice");
                store.add("boss:F7", marker);
                store.add("boss:M7", new HighlightStore.Marker(saved, 0x59FF0000, false, "Outline", 3));
            });
            var afterRestart = new HighlightStore(path);
            afterRestart.load();
            var dungeonStore = new HighlightStore(dungeonPath);
            dungeonStore.transaction(() -> {
                dungeonStore.add("room:Stairs", new HighlightStore.Marker(saved, 0xFF00FF00, true, "Filled", 2));
                dungeonStore.settings().style = "Filled";
            });
            var outlines = new HighlightController("dhighlight", dungeonPath, "Dungeon Highlights", true);
            check(outlines.drawsOutline() && !outlines.drawsFill(), "Dungeon Highlights is outline-only after loading old or edited settings");
            outlines.settings().style = "Both";
            outlines.settings().opacity = 100;
            check(!outlines.drawsFill(), "a manually edited style cannot enable filled dungeon highlights");
            outlines.settings().colorRgb = 0xFF5500;
            check(outlines.outlineColor(marker) == 0xFFFF5500, "changing the dungeon color updates existing markers immediately");
            var normal = new HighlightController("highlight", path, "Room Highlights", false);
            check(normal.drawsFill() && normal.outlineColor(marker) == 0xFF55FFFF,
                "the new profile does not change existing /highlight styles or marker colors");
            dungeonStore.transaction(() -> dungeonStore.clear("room:Stairs"));
            var separate = new HighlightStore(dungeonPath);
            separate.load();
            check(separate.markers("room:Stairs").isEmpty() && afterRestart.markers("room:Stairs").size() == 1,
                "clearing dungeon outlines never clears normal highlights");
            check(afterRestart.markers("room:Stairs").equals(java.util.List.of(marker)), "markers survive a complete reload");
            check(afterRestart.markers("room:Museum").isEmpty(), "room names isolate saved markers");
            check(afterRestart.markers("boss:F7").getFirst().color() != afterRestart.markers("boss:M7").getFirst().color(),
                "normal and master boss rooms retain independent highlights");
            afterRestart.transaction(() -> afterRestart.clear("room:Stairs"));
            var again = new HighlightStore(path);
            again.load();
            check(again.markers("room:Stairs").isEmpty() && again.markers("boss:F7").size() == 1,
                "clearing a room persists without touching another room");

            Files.writeString(brokenParent, "keep");
            var blocked = new HighlightStore(brokenParent.resolve("highlights.json"));
            try {
                blocked.transaction(() -> blocked.add("room:Stairs", marker));
                throw new AssertionError("Expected save failure");
            } catch (IOException expected) {
                check(blocked.markers("room:Stairs").isEmpty() && Files.readString(brokenParent).equals("keep"),
                    "failed saves roll back rather than claiming unsaved markers were stored");
            }
            Files.writeString(path, "{broken");
            try { again.load(); throw new AssertionError("Expected invalid JSON failure"); }
            catch (IOException expected) {
                check(Files.readString(path).equals("{broken") && again.markers("boss:F7").size() == 1,
                    "malformed files and existing loaded markers remain untouched");
            }
        } finally {
            Files.deleteIfExists(path);
            Files.deleteIfExists(dungeonPath);
            Files.deleteIfExists(brokenParent);
            Files.deleteIfExists(directory);
        }
        System.out.println("Room highlight rotation, scoping, and persistence checks passed.");
    }

    private static void check(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }

    private static void checkProcSequence() {
        var sequence = new com.peter.peterutils.dungeons.invincibility.InvincibilityProcSequence();
        check(sequence.proc("SPIRIT") == 1 && sequence.proc("BONZO") == 2 && sequence.proc("PHOENIX") == 3,
            "different effects retain their actual activation order");
        sequence.ready("SPIRIT");
        check(sequence.proc("SPIRIT") == 1, "a mask coming off cooldown starts a fresh chain");
        check(sequence.proc("SPIRIT") == 1, "repeat Spirit activation never becomes 2/3 because of cooldown drift");
        check(sequence.proc("PHOENIX") == 2, "next effect after Spirit is 2/3");
        sequence.ready("BONZO");
        check(sequence.proc("BONZO") == 3, "an unused ready mask does not reset a live chain");
        sequence.reset();
        check(sequence.proc("PHOENIX") == 1, "Phoenix can be first after death or a world change");
        sequence.ready("PHOENIX");
        check(sequence.proc("BONZO") == 1, "ready cooldowns reset the next proc regardless of its type");
    }
}
