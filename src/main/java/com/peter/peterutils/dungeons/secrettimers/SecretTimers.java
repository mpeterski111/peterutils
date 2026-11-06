package com.peter.peterutils.dungeons.secrettimers;

import com.peter.peterutils.MinecraftGuiAccess;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.peter.peterutils.ChatMessages;
import com.peter.peterutils.PeterUtilsClient;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Font;
import com.peter.peterutils.general.autoclicker.CpsHud;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.HashSet;
import java.util.HashMap;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/** Records the time the local player spends in each named secret room during a dungeon run. */
public final class SecretTimers {
    private static final Pattern SECRET_COUNT = Pattern.compile(
        "(?i)(?:secrets?\\s*:?\\s*(\\d+)\\s*/\\s*(\\d+)|(\\d+)\\s*/\\s*(\\d+)\\s*secrets?)");
    private static final int ROOM_SIZE = 32;
    private static final int MAP_GAP = 4;
    private static final byte MAP_GREEN = 30;
    private static final byte MAP_NORMAL_ROOM = 63;

    private static final Map<Integer, RoomInfo> ROOMS = loadRooms();
    private static final Map<String, Long> elapsedByRoom = new LinkedHashMap<>();
    private static final Set<Pos> completedRooms = new HashSet<>();
    private static final Set<Pos> firstSecretSeenRooms = new HashSet<>();
    private static final Set<Pos> activeRoomCells = new HashSet<>();
    private static final Map<String, Set<UUID>> otherPlayersByRoom = new HashMap<>();
    private static Pos physicalEntrance;
    private static Pos mapEntrance;
    private static int mapRoomSize;
    private static String currentRoom;
    private static Pos currentRoomPos;
    private static long currentRoomStarted;
    private static int tick;
    private static boolean summarySent;
    private static boolean summaryPending;
    private static int summaryQuietTicks;
    private static int lastSecretFound = -1;
    private static String pendingRoomTransition;
    private static int pendingRoomTransitionTicks;

    private SecretTimers() { }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(SecretTimers::tick);
        ClientReceiveMessageEvents.MODIFY_GAME.register((message, overlay) -> {
            if (!SecretTimersConfig.get().enabled) return message;
            String text = ChatFormatting.stripFormatting(message.getString());
            if (text == null) return message;
            if (overlay) updateSecretCount(text, System.nanoTime());
            else if (text.toUpperCase(Locale.ROOT).contains("EXTRA STATS")) {
                summaryPending = true;
                summaryQuietTicks = 12;
            } else if (summaryPending) {
                // Each line in the stats block postpones the summary. It prints after the
                // server has been quiet for 0.6 seconds, so our lines appear below all stats.
                summaryQuietTicks = 12;
            }
            return message;
        });
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> reset());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> reset());
    }

    public static void setEnabled(boolean enabled) {
        SecretTimersConfig.get().enabled = enabled;
        SecretTimersConfig.get().save();
        if (!enabled) reset();
    }

    public static void render(GuiGraphicsExtractor graphics, Minecraft client) {
        if (!SecretTimersConfig.get().enabled || !SecretTimersConfig.get().showTitle
            || PeterUtilsClient.isBossStarted()
            || currentRoom == null || currentRoomStarted == 0 || client.player == null
            || MinecraftGuiAccess.hudHidden(client) || MinecraftGuiAccess.screen(client) instanceof com.peter.peterutils.PeterUtilsHudScreen) return;

        long previous = elapsedByRoom.getOrDefault(currentRoom, 0L);
        long running = currentRoomStarted == 0 ? 0 : System.nanoTime() - currentRoomStarted;
        double seconds = (previous + running) / 1_000_000_000.0;
        String text = String.format(Locale.ROOT, "%.2fs", seconds);
        draw(graphics, client.font, text,
            hudX(client.getWindow().getGuiScaledWidth(), width(client.font, text)),
            hudY(client.getWindow().getGuiScaledHeight()));
    }

    public static void draw(GuiGraphicsExtractor graphics, Font font, String text, int x, int y) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(scale(), scale());
        graphics.text(font, text, 0, 0, 0xFF000000 | (SecretTimersConfig.get().textRgb & 0xFFFFFF), true);
        graphics.pose().popMatrix();
    }

    public static float scale() { return Math.max(0.5f, Math.min(3f, SecretTimersConfig.get().hudScale)); }
    public static int width(Font font, String text) { return (int) Math.ceil(font.width(text) * scale()); }
    public static int height(Font font) { return (int) Math.ceil(font.lineHeight * scale()); }
    public static int hudX(int screenWidth, int width) {
        int configured = SecretTimersConfig.get().hudX;
        return CpsHud.clampX(configured < 0 ? (screenWidth - width) / 2 : configured, screenWidth, width);
    }
    public static int hudY(int screenHeight) {
        int configured = SecretTimersConfig.get().hudY;
        int height = height(Minecraft.getInstance().font);
        return CpsHud.clampY(configured < 0 ? (int) (screenHeight * 0.35f) - height / 2 : configured,
            screenHeight, height);
    }

    private static void tick(Minecraft client) {
        if (!SecretTimersConfig.get().enabled || client.player == null || client.level == null) return;
        if (PeterUtilsClient.isBossStarted()) {
            leaveCurrent(System.nanoTime());
            return;
        }
        if (summaryPending && summaryQuietTicks > 0 && --summaryQuietTicks == 0) {
            summaryPending = false;
            showSummary(System.nanoTime());
        }
        if (++tick % 4 != 0) return;

        MapItemSavedData map = dungeonMap(client);
        if (map == null) return;
        if (!calibrate(client, map)) return;

        Pos physical = physicalRoomPos(client.player.getX(), client.player.getZ());
        Pos mapPos = physicalToMap(physical);
        if (completedRooms.contains(physical) || hasGreenCheckmark(map, mapPos)) {
            completedRooms.add(physical);
            completedRooms.addAll(activeRoomCells);
            leaveCurrent(System.nanoTime());
            return;
        }
        // Once an attempt is running, a transient map-color update must not erase it.
        // A confirmed green check above, a real room transition below, or boss entry
        // are the only authoritative stop conditions.
        if (colorAt(map, mapPos.x, mapPos.z) != MAP_NORMAL_ROOM && currentRoom == null) return;

        RoomInfo room = ROOMS.get(columnAt(client.level, physical).hashCode());
        // An unknown core commonly means the room's centre column is not loaded yet. Keep the
        // current clock running until the client has enough blocks to make a positive transition.
        if (room == null) return;
        if (room.secrets <= 0 || !"normal".equalsIgnoreCase(room.type)) {
            if (confirmTransition("<non-secret>")) leaveCurrent(System.nanoTime());
            return;
        }
        if (currentRoom != null && !room.name.equals(currentRoom)
            && !confirmTransition(room.name + '@' + physical.x + ',' + physical.z)) return;
        pendingRoomTransition = null;
        pendingRoomTransitionTicks = 0;
        enter(room.name, physical, System.nanoTime());
        recordOtherPlayers(client, physical, room.name);
    }

    private static boolean confirmTransition(String transition) {
        if (!transition.equals(pendingRoomTransition)) {
            pendingRoomTransition = transition;
            pendingRoomTransitionTicks = 1;
            return false;
        }
        return ++pendingRoomTransitionTicks >= 3;
    }

    private static void enter(String room, Pos roomPos, long now) {
        if (room.equals(currentRoom)) {
            currentRoomPos = roomPos;
            activeRoomCells.add(roomPos);
            return;
        }
        leaveCurrent(now);
        currentRoom = room;
        currentRoomPos = roomPos;
        activeRoomCells.add(roomPos);
        currentRoomStarted = SecretTimersConfig.get().timingMode == 1 ? now : 0;
        summarySent = false;
    }

    private static void updateSecretCount(String actionBar, long now) {
        var matcher = SECRET_COUNT.matcher(actionBar);
        while (matcher.find()) {
            String foundText = matcher.group(1) != null ? matcher.group(1) : matcher.group(3);
            String totalText = matcher.group(2) != null ? matcher.group(2) : matcher.group(4);
            int found = Integer.parseInt(foundText);
            int total = Integer.parseInt(totalText);
            int previousFound = lastSecretFound;
            lastSecretFound = found;
            if (currentRoom != null && currentRoomStarted == 0 && currentRoomPos != null
                && SecretTimersConfig.get().timingMode == 0
                && (previousFound < 0 ? found > 0 : found > previousFound)
                && firstSecretSeenRooms.add(currentRoomPos)) {
                currentRoomStarted = now;
            }
        }
    }

    private static void recordOtherPlayers(Minecraft client, Pos roomPos, String roomName) {
        if (client.player == null || client.level == null || client.getConnection() == null) return;
        Set<UUID> roomPlayers = otherPlayersByRoom.computeIfAbsent(roomName, ignored -> new HashSet<>());
        if (roomPlayers.size() >= 4) return;
        for (var entity : client.level.entitiesForRendering()) {
            if (entity instanceof Player player && player != client.player && player.isAlive()
                && !player.isSpectator()
                && client.getConnection().getPlayerInfo(player.getUUID()) != null
                && physicalRoomPos(player.getX(), player.getZ()).equals(roomPos)) {
                roomPlayers.add(player.getUUID());
                if (roomPlayers.size() >= 4) return;
            }
        }
    }

    private static void leaveCurrent(long now) {
        if (currentRoom == null) return;
        if (currentRoomStarted != 0) {
            elapsedByRoom.merge(currentRoom, Math.max(0, now - currentRoomStarted), Long::sum);
        }
        currentRoom = null;
        currentRoomPos = null;
        currentRoomStarted = 0;
        activeRoomCells.clear();
        pendingRoomTransition = null;
        pendingRoomTransitionTicks = 0;
    }

    /** Completed normal rooms retain their brown tile and receive a green check overlay. */
    private static boolean hasGreenCheckmark(MapItemSavedData map, Pos roomCorner) {
        int greenPixels = 0;
        for (int z = 0; z < mapRoomSize; z++) {
            for (int x = 0; x < mapRoomSize; x++) {
                if (colorAt(map, roomCorner.x + x, roomCorner.z + z) == MAP_GREEN && ++greenPixels >= 5) return true;
            }
        }
        return false;
    }

    private static void showSummary(long now) {
        if (summarySent) return;
        leaveCurrent(now);
        summarySent = true;
        Minecraft client = Minecraft.getInstance();
        for (Map.Entry<String, Long> entry : elapsedByRoom.entrySet()) {
            int otherPlayers = Math.min(4, otherPlayersByRoom.getOrDefault(entry.getKey(), Set.of()).size());
            String seconds = String.format(Locale.ROOT, "%.2fs", entry.getValue() / 1_000_000_000.0);
            Component line;
            if (SecretTimersConfig.get().timingMode == 0) {
                var secretsLine = ChatMessages.grey("PA> Secrets took ")
                    .append(Component.literal(seconds).withStyle(ChatFormatting.GOLD))
                    .append(ChatMessages.grey(" in "))
                    .append(Component.literal(entry.getKey()).withStyle(ChatFormatting.GREEN));
                if (otherPlayers > 0) secretsLine.append(ChatMessages.grey(" (You + " + otherPlayers
                    + (otherPlayers == 1 ? " other player)" : " other players)")));
                line = secretsLine;
            } else {
                line = ChatMessages.grey(otherPlayers == 0 ? "PA> You were in "
                        : "PA> You + " + otherPlayers + (otherPlayers == 1 ? " other player were in " : " other players were in "))
                    .append(Component.literal(entry.getKey()).withStyle(ChatFormatting.GREEN))
                    .append(ChatMessages.grey(" for "))
                    .append(Component.literal(seconds).withStyle(ChatFormatting.GOLD));
            }
            final Component summaryLine = line;
            client.execute(() -> {
                if (client.player != null) client.player.sendSystemMessage(summaryLine);
            });
        }
    }

    private static boolean calibrate(Minecraft client, MapItemSavedData map) {
        if (physicalEntrance == null) {
            for (var entity : client.level.entitiesForRendering()) {
                if (entity instanceof ArmorStand stand && stand.getCustomName() != null
                    && stand.getCustomName().getString().contains("Mort")) {
                    physicalEntrance = physicalRoomPos(stand.getX(), stand.getZ());
                    break;
                }
            }
        }
        if (mapEntrance == null) {
            for (int z = 0; z < 128 && mapEntrance == null; z++) {
                for (int x = 0; x < 128; x++) {
                    if (colorAt(map, x, z) != MAP_GREEN || colorAt(map, x - 1, z) == MAP_GREEN
                        || colorAt(map, x, z - 1) == MAP_GREEN) continue;
                    int run = 0;
                    while (colorAt(map, x + run, z) == MAP_GREEN) run++;
                    if (run > 5 && colorAt(map, x, z + run - 1) == MAP_GREEN) {
                        mapEntrance = new Pos(x, z);
                        mapRoomSize = run;
                        break;
                    }
                }
            }
        }
        return physicalEntrance != null && mapEntrance != null && mapRoomSize > 0;
    }

    private static MapItemSavedData dungeonMap(Minecraft client) {
        var items = client.player.getInventory().getNonEquipmentItems();
        if (items.size() <= 8) return null;
        var mapId = items.get(8).get(DataComponents.MAP_ID);
        return mapId == null ? null : MapItem.getSavedData(mapId, client.level);
    }

    private static Pos physicalRoomPos(double x, double z) {
        int px = (int) (x + 8.5);
        int pz = (int) (z + 8.5);
        return new Pos(px - Math.floorMod(px, ROOM_SIZE) - 8, pz - Math.floorMod(pz, ROOM_SIZE) - 8);
    }

    private static Pos physicalToMap(Pos physical) {
        int step = mapRoomSize + MAP_GAP;
        return new Pos((physical.x - physicalEntrance.x) / ROOM_SIZE * step + mapEntrance.x,
            (physical.z - physicalEntrance.z) / ROOM_SIZE * step + mapEntrance.z);
    }

    private static byte colorAt(MapItemSavedData map, int x, int z) {
        return x < 0 || z < 0 || x >= 128 || z >= 128 ? -1 : map.colors[x + (z << 7)];
    }

    private static String columnAt(Level level, Pos corner) {
        StringBuilder result = new StringBuilder(1024);
        int x = corner.x + 15;
        int z = corner.z + 15;
        boolean foundHighest = false;
        int bedrock = 0;
        for (int y = 140; y >= 12; y--) {
            var state = level.getBlockState(new BlockPos(x, y, z));
            if (!foundHighest) {
                if (!state.isAir() && state.getBlock() != Blocks.GOLD_BLOCK) foundHighest = true;
                else result.append('0');
            }
            if (!foundHighest) continue;
            if (state.isAir() && bedrock >= 2 && y < 69) {
                result.append("0".repeat(y - 11));
                break;
            }
            if (state.getBlock() == Blocks.BEDROCK) bedrock++;
            else {
                bedrock = 0;
                if (state.getBlock() == Blocks.OAK_PLANKS || state.getBlock() == Blocks.TRAPPED_CHEST
                    || state.getBlock() == Blocks.CHEST) continue;
            }
            result.append(state.getBlock());
        }
        return result.toString();
    }

    private static Map<Integer, RoomInfo> loadRooms() {
        Map<Integer, RoomInfo> result = new java.util.HashMap<>();
        try (InputStream stream = SecretTimers.class.getResourceAsStream("/assets/peterutils/rooms.json")) {
            if (stream == null) return result;
            var array = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonArray();
            for (JsonElement element : array) {
                JsonObject object = element.getAsJsonObject();
                RoomInfo info = new RoomInfo(object.get("name").getAsString(), object.get("type").getAsString(),
                    object.has("secrets") ? object.get("secrets").getAsInt() : 0);
                for (JsonElement core : object.getAsJsonArray("cores")) result.put(core.getAsInt(), info);
            }
            PeterUtilsClient.LOGGER.info("[Secret Timers] Loaded {} room cores", result.size());
        } catch (Exception e) {
            PeterUtilsClient.LOGGER.error("[Secret Timers] Failed to load room database", e);
        }
        return result;
    }

    private static void reset() {
        elapsedByRoom.clear();
        completedRooms.clear();
        firstSecretSeenRooms.clear();
        activeRoomCells.clear();
        otherPlayersByRoom.clear();
        physicalEntrance = null;
        mapEntrance = null;
        mapRoomSize = 0;
        currentRoom = null;
        currentRoomPos = null;
        currentRoomStarted = 0;
        tick = 0;
        summarySent = false;
        summaryPending = false;
        summaryQuietTicks = 0;
        lastSecretFound = -1;
        pendingRoomTransition = null;
        pendingRoomTransitionTicks = 0;
    }

    private record Pos(int x, int z) { }
    private record RoomInfo(String name, String type, int secrets) { }
}
