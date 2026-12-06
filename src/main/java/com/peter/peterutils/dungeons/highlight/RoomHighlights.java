package com.peter.peterutils.dungeons.highlight;

import java.util.function.Consumer;

/** Existing /highlight profile; its saved file and marker colors stay compatible. */
public final class RoomHighlights {
    private static final HighlightController CONTROLLER = new HighlightController(
        "highlight", "peterutils-room-highlights.json", "Room Highlights", false);

    private RoomHighlights() { }

    public static void register() { CONTROLLER.register(); }
    public static HighlightStore.Settings settings() { return CONTROLLER.settings(); }
    public static boolean editing() { return CONTROLLER.editing(); }
    public static void configure(Consumer<HighlightStore.Settings> action) { CONTROLLER.configure(action); }
    public static void setEditing(boolean enabled) { CONTROLLER.setEditing(enabled); }
    public static void toggleTarget() { CONTROLLER.toggleTarget(); }
    public static void clearRoom() { CONTROLLER.clearRoom(); }
}
