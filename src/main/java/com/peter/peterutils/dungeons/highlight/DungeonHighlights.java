package com.peter.peterutils.dungeons.highlight;

import java.util.function.Consumer;

/** Outline-only etherwarp waypoints, stored separately from /highlight. */
public final class DungeonHighlights {
    private static final HighlightController CONTROLLER = new HighlightController(
        "dhighlight", "peterutils-dungeon-highlights.json", "Dungeon Highlights", true);

    private DungeonHighlights() { }

    public static void register() { CONTROLLER.register(); }
    public static HighlightStore.Settings settings() { return CONTROLLER.settings(); }
    public static boolean editing() { return CONTROLLER.editing(); }
    public static void configure(Consumer<HighlightStore.Settings> action) { CONTROLLER.configure(action); }
    public static void setEditing(boolean enabled) { CONTROLLER.setEditing(enabled); }
    public static void toggleTarget() { CONTROLLER.toggleTarget(); }
    public static void clearRoom() { CONTROLLER.clearRoom(); }
}
