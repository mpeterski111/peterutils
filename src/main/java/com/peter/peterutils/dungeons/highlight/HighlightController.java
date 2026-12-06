package com.peter.peterutils.dungeons.highlight;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.peter.peterutils.MinecraftGuiAccess;
import com.peter.peterutils.PeterUtilsClient;
import com.peter.peterutils.dungeons.starmob.StarMobBoxes;
import com.peter.peterutils.dungeons.starmob.StarMobRenderTypes;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Blade Addons' waypoint editing/rendering, extended with persistent room-local positions. */
final class HighlightController {
    private record Drawing(HighlightGeometry.Bounds box, HighlightStore.Marker marker) { }
    private final HighlightRooms ROOMS = new HighlightRooms();
    private boolean storageReady = true;
    private final HighlightStore STORE;
    private boolean editing;
    private int ticks;
    private ClientLevel renderWorld;
    private HighlightRooms.Context context;
    private List<Drawing> drawings = List.of();

    private static HighlightController activeEditor;
    private final String commandName;
    private final Path path;
    private final String moduleName;
    private final boolean outlineOnly;

    HighlightController(String commandName, String fileName, String moduleName, boolean outlineOnly) {
        this(commandName, FabricLoader.getInstance().getConfigDir().resolve(fileName), moduleName, outlineOnly);
    }

    HighlightController(String commandName, Path path, String moduleName, boolean outlineOnly) {
        this.commandName = commandName;
        this.path = path;
        this.moduleName = moduleName;
        this.outlineOnly = outlineOnly;
        STORE = load();
        enforceMode();
    }

    private void enforceMode() {
        if (outlineOnly) { settings().style = "Outline"; settings().opacity = 0; }
    }

    boolean drawsFill() { return !outlineOnly && settings().drawFill(); }
    boolean drawsOutline() { return outlineOnly || settings().drawOutline(); }
    int outlineColor(HighlightStore.Marker marker) {
        int rgb = outlineOnly ? settings().colorRgb : marker.color();
        return 0xFF000000 | (rgb & 0xFFFFFF);
    }

    public HighlightStore.Settings settings() { return STORE.settings(); }
    public boolean editing() { return editing; }

    private HighlightStore load() {
        var store = new HighlightStore(path);
        try { store.load(); }
        catch (IOException exception) {
            storageReady = false;
            PeterUtilsClient.LOGGER.error("Couldn't read room highlights; leaving the file untouched", exception);
        }
        return store;
    }

    public void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(command());
            dispatcher.register(ClientCommands.literal("pu").then(command()));
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.level != renderWorld) { reset(); renderWorld = client.level; }
            if (client.player == null || client.level == null || !settings().enabled || settings().rooms.isEmpty()) {
                drawings = List.of();
                return;
            }
            if (++ticks % 5 == 0) refresh(client);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> reset());
        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> {
            if (!overlay && HighlightRooms.isRunEntry(message.getString())) reset();
            return true;
        });
        LevelRenderEvents.COLLECT_SUBMITS.register(this::render);
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (editing && settings().enabled && hand == InteractionHand.MAIN_HAND && player == Minecraft.getInstance().player)
                changeAt(hit.getBlockPos(), "toggle");
            // Match Blade: editing does not consume normal block interactions.
            return InteractionResult.PASS;
        });
    }

    public void configure(Consumer<HighlightStore.Settings> action) {
        if (persist(() -> { action.accept(settings()); enforceMode(); })) refresh(Minecraft.getInstance());
    }

    public void toggleTarget() { looking("toggle"); }

    public void setEditing(boolean enabled) {
        if (enabled && activeEditor != null && activeEditor != this) activeEditor.editing = false;
        editing = enabled;
        if (enabled) activeEditor = this;
        else if (activeEditor == this) activeEditor = null;
        feedback("Edit mode " + (enabled ? "on: right-click blocks to toggle highlights." : "off."));
    }

    public void clearRoom() {
        var room = currentRoom();
        if (room == null) return;
        int count = STORE.markers(room.key()).size();
        if (persist(() -> STORE.clear(room.key()))) {
            refresh(Minecraft.getInstance());
            feedback("Removed " + count + " highlights from " + room.name() + ".");
        }
    }

    private LiteralArgumentBuilder<FabricClientCommandSource> command() {
        var sizeZ = ClientCommands.argument("dz", DoubleArgumentType.doubleArg(0.01, 128))
            .executes(ctx -> addCoordinates(ctx, true));
        var sizeY = ClientCommands.argument("dy", DoubleArgumentType.doubleArg(0.01, 256)).then(sizeZ);
        var sizeX = ClientCommands.argument("dx", DoubleArgumentType.doubleArg(0.01, 128)).then(sizeY);
        var positionZ = ClientCommands.argument("z", DoubleArgumentType.doubleArg())
            .executes(ctx -> addCoordinates(ctx, false)).then(sizeX);
        var positionY = ClientCommands.argument("y", DoubleArgumentType.doubleArg()).then(positionZ);
        var positionX = ClientCommands.argument("x", DoubleArgumentType.doubleArg()).then(positionY);
        var add = ClientCommands.literal("add").executes(ctx -> looking("add")).then(positionX);
        return ClientCommands.literal(commandName)
            .executes(ctx -> looking("toggle"))
            .then(add)
            .then(ClientCommands.literal("here").executes(ctx -> {
                var player = Minecraft.getInstance().player;
                return player == null ? 0 : changeAt(player.getOnPos(), "add");
            }))
            .then(ClientCommands.literal("remove").executes(ctx -> looking("remove"))
                .then(ClientCommands.argument("radius", DoubleArgumentType.doubleArg(0.01, 256))
                    .executes(ctx -> removeNearby(DoubleArgumentType.getDouble(ctx, "radius")))))
            .then(ClientCommands.literal("edit").executes(ctx -> { setEditing(!editing); return 1; }))
            .then(ClientCommands.literal("clear").executes(ctx -> { clearRoom(); return 1; }))
            .then(ClientCommands.literal("list").executes(ctx -> list()))
            .then(ClientCommands.literal("reload").executes(ctx -> {
                try { STORE.load(); enforceMode(); storageReady = true; refresh(Minecraft.getInstance()); feedback("Highlights reloaded."); return 1; }
                catch (IOException exception) { feedback("Couldn't reload highlights; your file was left untouched."); return 0; }
            }));
    }

    private int addCoordinates(CommandContext<FabricClientCommandSource> ctx, boolean sized) {
        double x = DoubleArgumentType.getDouble(ctx, "x"), y = DoubleArgumentType.getDouble(ctx, "y"), z = DoubleArgumentType.getDouble(ctx, "z");
        double dx = sized ? DoubleArgumentType.getDouble(ctx, "dx") : 1;
        double dy = sized ? DoubleArgumentType.getDouble(ctx, "dy") : 1;
        double dz = sized ? DoubleArgumentType.getDouble(ctx, "dz") : 1;
        return change(new HighlightGeometry.Bounds(x, y, z, x + dx, y + dy, z + dz), "add");
    }

    private int looking(String action) {
        Minecraft client = Minecraft.getInstance();
        // The command is executed with chat open, so take a fresh camera pick.
        if (client.player != null && client.player.pick(client.player.blockInteractionRange(), 1f, false) instanceof BlockHitResult hit
            && hit.getType() == HitResult.Type.BLOCK) return changeAt(hit.getBlockPos(), action);
        feedback("Look at a block first, or use /" + commandName + " here for the block beneath you.");
        return 0;
    }

    private int changeAt(BlockPos position, String action) {
        return change(HighlightGeometry.Bounds.block(position.getX(), position.getY(), position.getZ()), action);
    }

    private int change(HighlightGeometry.Bounds box, String action) {
        var room = currentRoom();
        if (room == null) return 0;
        if (!box.valid() || !room.contains(box.minX() + 0.001, box.minY(), box.minZ() + 0.001)
            || !room.contains(box.maxX() - 0.001, box.maxY() - 0.001, box.maxZ() - 0.001)
            || !room.contains(box.minX() + 0.001, box.minY(), box.maxZ() - 0.001)
            || !room.contains(box.maxX() - 0.001, box.minY(), box.minZ() + 0.001)) {
            feedback("That block or box is outside your current room.");
            return 0;
        }
        var local = room.frame().local(box);
        var existing = STORE.markers(room.key()).stream().filter(marker -> marker.box().contains(
            (local.minX() + local.maxX()) / 2, (local.minY() + local.maxY()) / 2, (local.minZ() + local.maxZ()) / 2)).findFirst();
        if (existing.isPresent()) {
            if (action.equals("add")) { feedback("That block is already highlighted in " + room.name() + "."); return 0; }
            if (!persist(() -> STORE.remove(room.key(), existing.get().box()))) return 0;
            feedback("Removed highlight from " + room.name() + ".");
        } else {
            if (action.equals("remove")) { feedback("No highlight at that block in " + room.name() + "."); return 0; }
            var config = settings();
            int color = ((int) Math.round(config.opacity * 2.55) << 24) | (config.colorRgb & 0xFFFFFF);
            var marker = new HighlightStore.Marker(local, color, config.throughWalls, config.style, config.lineWidth);
            if (!persist(() -> STORE.add(room.key(), marker))) return 0;
            feedback("Saved highlight for " + room.name() + "." + (config.enabled ? "" : " Enable " + moduleName + " to see it."));
        }
        refresh(Minecraft.getInstance());
        return 1;
    }

    private int removeNearby(double radius) {
        var room = currentRoom();
        var player = Minecraft.getInstance().player;
        if (room == null || player == null) return 0;
        var matches = STORE.markers(room.key()).stream().filter(marker -> {
            var box = room.frame().world(marker.box());
            double dx = (box.minX() + box.maxX()) / 2 - player.getX();
            double dy = (box.minY() + box.maxY()) / 2 - player.getY();
            double dz = (box.minZ() + box.maxZ()) / 2 - player.getZ();
            return dx * dx + dy * dy + dz * dz <= radius * radius;
        }).toList();
        if (!persist(() -> matches.forEach(marker -> STORE.remove(room.key(), marker.box())))) return 0;
        refresh(Minecraft.getInstance());
        feedback("Removed " + matches.size() + " highlights from " + room.name() + ".");
        return 1;
    }

    private int list() {
        var room = currentRoom();
        if (room == null) return 0;
        var markers = STORE.markers(room.key());
        feedback(room.name() + ": " + markers.size() + " saved highlights.");
        for (var marker : markers) {
            var box = room.frame().world(marker.box());
            feedback(String.format(java.util.Locale.ROOT, "  %.2f %.2f %.2f", box.minX(), box.minY(), box.minZ()));
        }
        return 1;
    }

    private HighlightRooms.Context currentRoom() {
        var room = ROOMS.current(Minecraft.getInstance());
        if (room == null) feedback("Room or rotation isn't loaded yet. Stay inside a dungeon room and try again. Boss rooms also need a detected floor.");
        return room;
    }

    private boolean persist(Runnable action) {
        if (!storageReady) { feedback("Couldn't read the highlights file. Fix it and use /" + commandName + " reload; it has not been overwritten."); return false; }
        try { STORE.transaction(action); return true; }
        catch (IOException | RuntimeException exception) {
            PeterUtilsClient.LOGGER.error("Couldn't save room highlights", exception);
            feedback("Couldn't save highlights. Previous markers were preserved.");
            return false;
        }
    }

    private void feedback(String text) {
        var player = Minecraft.getInstance().player;
        if (player != null) player.sendSystemMessage(Component.literal("[PeterUtils] " + (outlineOnly ? moduleName + ": " : "") + text));
    }

    private void reset() {
        if (activeEditor == this) activeEditor = null;
        ROOMS.reset(); context = null; renderWorld = null; drawings = List.of(); editing = false; ticks = 0;
    }

    private void refresh(Minecraft client) {
        renderWorld = client.level;
        context = ROOMS.current(client);
        if (context == null || !settings().enabled) { drawings = List.of(); return; }
        List<Drawing> next = new ArrayList<>();
        for (var marker : STORE.markers(context.key())) {
            var box = context.frame().world(marker.box());
            next.add(new Drawing(box, marker));
        }
        drawings = List.copyOf(next);
    }

    private void render(LevelRenderContext event) {
        Minecraft client = Minecraft.getInstance();
        if (!settings().enabled || client.level == null || client.level != renderWorld || client.player == null
            || context == null || !context.contains(client.player.getX(), client.player.getY(), client.player.getZ())
            || MinecraftGuiAccess.hudHidden(client)) return;
        var camera = event.levelState().cameraRenderState;
        if (camera == null || !camera.initialized) return;
        var appearance = settings();
        for (var drawing : drawings) {
            var marker = drawing.marker;
            var worldBox = drawing.box;
            if (appearance.hideInside && worldBox.containsCamera(camera.pos.x, camera.pos.y, camera.pos.z)) continue;
            var box = new AABB(worldBox.minX(), worldBox.minY(), worldBox.minZ(), worldBox.maxX(), worldBox.maxY(), worldBox.maxZ())
                .move(-camera.pos.x, -camera.pos.y, -camera.pos.z);
            var pose = event.poseStack();
            int fillColor = appearance.fillColor(marker);
            if (drawsFill()) event.submitNodeCollector().submitCustomGeometry(pose,
                marker.throughWalls() ? StarMobRenderTypes.FILLED : net.minecraft.client.renderer.rendertype.RenderTypes.debugFilledBox(),
                (matrix, vertices) -> StarMobBoxes.fill(matrix, vertices, box, fillColor));
            int outlineColor = outlineColor(marker);
            if (drawsOutline()) event.submitNodeCollector().submitCustomGeometry(pose,
                marker.throughWalls() ? StarMobRenderTypes.OUTLINE : net.minecraft.client.renderer.rendertype.RenderTypes.lines(),
                (matrix, vertices) -> StarMobBoxes.outline(matrix, vertices, box, outlineColor, appearance.lineWidth));
        }
    }
}
