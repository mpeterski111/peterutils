package com.peter.peterutils.dungeons.highlight;

import com.google.gson.JsonParser;
import com.peter.peterutils.PeterUtilsClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.scores.DisplaySlot;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** Uses the bundled room cores and Noamm's blue-terracotta corner convention. */
public final class HighlightRooms {
    public record Cell(int x, int z) {
        public boolean inGrid() { return x >= 0 && x < 6 && z >= 0 && z < 6; }
        int centerX() { return -185 + 32 * x; }
        int centerZ() { return -185 + 32 * z; }
        public static Cell at(double x, double z) {
            return new Cell(Math.floorDiv((int) Math.floor(x) + 200, 32), Math.floorDiv((int) Math.floor(z) + 200, 32));
        }
    }

    public record RoomData(String name, String type, String shape) {
        int tiles() {
            return switch (shape) { case "1x2" -> 2; case "1x3", "L" -> 3; case "1x4", "2x2" -> 4; default -> 1; };
        }
    }

    public record Context(String key, String name, HighlightGeometry.Frame frame, Set<Cell> cells,
                          HighlightGeometry.Bounds bossBounds) {
        public boolean contains(double x, double y, double z) {
            return bossBounds != null ? bossBounds.contains(x, y, z) : y >= 0 && y <= 160 && cells.contains(Cell.at(x, z));
        }
    }

    private static final Pattern FLOOR = Pattern.compile("The\\s+Catacombs\\s*\\(([FM][1-7])\\)", Pattern.CASE_INSENSITIVE);
    private static final Pattern ENTRY = Pattern.compile("^(?:\\[[^]]+]\\s*)?[A-Za-z0-9_]{1,16} entered (?:The )?Catacombs(?:, Floor [IVX]+| \\([FM][1-7]\\))?!$", Pattern.CASE_INSENSITIVE);
    private static final Map<Integer, RoomData> ROOMS = loadRooms();
    private static final HighlightGeometry.Bounds[] BOSSES = {
        new HighlightGeometry.Bounds(-72, 55, -40, -14, 147, 49),
        new HighlightGeometry.Bounds(-40, 54, -40, 24, 100, 59),
        new HighlightGeometry.Bounds(-40, 64, -40, 42, 119, 37),
        new HighlightGeometry.Bounds(-40, 53, -40, 50, 113, 47),
        new HighlightGeometry.Bounds(-40, 53, -8, 50, 113, 118),
        new HighlightGeometry.Bounds(-40, 51, -8, 22, 111, 134),
        new HighlightGeometry.Bounds(-8, 0, -8, 134, 256, 147)
    };

    private final Map<Cell, RoomData> identified = new HashMap<>();
    private final Map<Cell, Context> frames = new HashMap<>();
    private ClientLevel world;
    private String floor;
    private boolean boss;

    static RoomData roomByCore(int core) { return ROOMS.get(core); }

    public void reset() {
        world = null; floor = null; boss = false;
        identified.clear(); frames.clear();
    }

    public Context current(Minecraft client) {
        if (world != client.level) { reset(); world = client.level; }
        if (world == null || client.player == null || client.getCurrentServer() == null) return null;
        String host = client.getCurrentServer().ip.toLowerCase(Locale.ROOT).split(":", 2)[0];
        if (!host.equals("hypixel.net") && !host.endsWith(".hypixel.net")) return null;
        readFloor();
        if (floor == null && PeterUtilsClient.isMasterSeven(client)) floor = "M7";
        double x = client.player.getX(), y = client.player.getY(), z = client.player.getZ();
        Cell cell = Cell.at(x, z);
        if (floor != null) {
            var bounds = BOSSES[floor.charAt(1) - '1'];
            boss |= bounds.contains(x, y, z) && (PeterUtilsClient.isBossStarted() || !cell.inGrid());
            if (boss) return bounds.contains(x, y, z) ? new Context("boss:" + floor, floor + " Boss",
                new HighlightGeometry.Frame((int) bounds.minX(), (int) bounds.minZ(), 0), Set.of(), bounds) : null;
        }
        if (!cell.inGrid() || (!PeterUtilsClient.isInDungeon() && floor == null)) return null;
        if (frames.containsKey(cell)) return frames.get(cell);
        RoomData data = identify(cell);
        if (data == null) return null;
        Set<Cell> cells = new HashSet<>();
        ArrayDeque<Cell> pending = new ArrayDeque<>();
        pending.add(cell);
        while (!pending.isEmpty()) {
            Cell next = pending.remove();
            if (cells.contains(next) || !next.inGrid()) continue;
            RoomData neighbor = identify(next);
            if (neighbor == null || !neighbor.name.equals(data.name)) continue;
            cells.add(next);
            pending.add(new Cell(next.x - 1, next.z)); pending.add(new Cell(next.x + 1, next.z));
            pending.add(new Cell(next.x, next.z - 1)); pending.add(new Cell(next.x, next.z + 1));
        }
        if (cells.size() != data.tiles()) return null;
        int minX = cells.stream().mapToInt(Cell::centerX).min().orElseThrow();
        int maxX = cells.stream().mapToInt(Cell::centerX).max().orElseThrow();
        int minZ = cells.stream().mapToInt(Cell::centerZ).min().orElseThrow();
        int maxZ = cells.stream().mapToInt(Cell::centerZ).max().orElseThrow();
        Cell main = cells.stream().min(java.util.Comparator.comparingInt(Cell::x).thenComparingInt(Cell::z)).orElseThrow();
        int roof = highest(main.centerX(), main.centerZ());
        if (roof < 0) return null;
        HighlightGeometry.Frame frame = null;
        int[] xs = {minX - 15, maxX + 15, maxX + 15, minX - 15};
        int[] zs = {minZ - 15, minZ - 15, maxZ + 15, maxZ + 15};
        if ("FAIRY".equalsIgnoreCase(data.type)) frame = new HighlightGeometry.Frame(xs[0], zs[0], 0);
        else if ("L".equals(data.shape)) {
            for (Cell tile : cells) {
                int[] tx = {tile.centerX() - 15, tile.centerX() + 15, tile.centerX() + 15, tile.centerX() - 15};
                int[] tz = {tile.centerZ() - 15, tile.centerZ() - 15, tile.centerZ() + 15, tile.centerZ() + 15};
                for (int i = 0; i < 4; i++) if (blue(tx[i], roof, tz[i])) frame = new HighlightGeometry.Frame(tx[i], tz[i], i);
            }
        } else for (int i = 0; i < 4; i++) if (blue(xs[i], roof, zs[i])) frame = new HighlightGeometry.Frame(xs[i], zs[i], i);
        if (frame == null) return null;
        Context context = new Context("room:" + data.name, data.name, frame, Set.copyOf(cells), null);
        for (Cell tile : cells) frames.put(tile, context);
        return context;
    }

    private boolean blue(int x, int y, int z) {
        BlockPos position = new BlockPos(x, y, z);
        return world.hasChunkAt(position) && BuiltInRegistries.BLOCK.getKey(world.getBlockState(position).getBlock())
            .toString().equals("minecraft:blue_terracotta");
    }

    private int highest(int x, int z) {
        if (!world.hasChunkAt(new BlockPos(x, 70, z))) return -1;
        for (int y = 255; y >= 0; y--) {
            var state = world.getBlockState(new BlockPos(x, y, z));
            if (!state.isAir() && !state.is(Blocks.GOLD_BLOCK)) return y;
        }
        return -1;
    }

    private RoomData identify(Cell cell) {
        if (!cell.inGrid()) return null;
        if (identified.containsKey(cell)) return identified.get(cell);
        int x = cell.centerX(), z = cell.centerZ();
        if (!world.hasChunkAt(new BlockPos(x, 70, z))) return null;
        // Match the legacy core hashes already bundled for Secret Timers.
        StringBuilder column = new StringBuilder(1024);
        boolean top = false;
        int bedrock = 0;
        for (int y = 140; y >= 12; y--) {
            var state = world.getBlockState(new BlockPos(x, y, z));
            if (!top) {
                if (!state.isAir() && !state.is(Blocks.GOLD_BLOCK)) top = true;
                else column.append('0');
            }
            if (!top) continue;
            if (state.isAir() && bedrock >= 2 && y < 69) { column.append("0".repeat(y - 11)); break; }
            if (state.is(Blocks.BEDROCK)) bedrock++;
            else {
                bedrock = 0;
                if (state.is(Blocks.OAK_PLANKS) || state.is(Blocks.TRAPPED_CHEST) || state.is(Blocks.CHEST)) continue;
            }
            column.append(state.getBlock());
        }
        RoomData data = ROOMS.get(column.toString().hashCode());
        if (data != null) identified.put(cell, data);
        return data;
    }

    public static String floorFrom(String text) {
        var match = FLOOR.matcher(text.replaceAll("§.", ""));
        return match.find() && !text.toLowerCase(Locale.ROOT).contains("queue") ? match.group(1).toUpperCase(Locale.ROOT) : null;
    }

    public static boolean isRunEntry(String text) {
        return ENTRY.matcher(text.replaceAll("§.", "").strip()).matches();
    }

    private void readFloor() {
        var scoreboard = world.getScoreboard();
        var objective = scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);
        if (objective == null) return;
        for (var score : scoreboard.listPlayerScores(objective)) {
            String owner = score.owner();
            if (owner == null) continue;
            var team = scoreboard.getPlayersTeam(owner);
            String text = score.display() == null ? owner : score.display().getString();
            String found = floorFrom(text);
            if (found == null && team != null) found = floorFrom(team.getPlayerPrefix().getString() + team.getPlayerSuffix().getString());
            if (found != null) {
                if (floor != null && !floor.equals(found)) { identified.clear(); frames.clear(); boss = false; }
                floor = found;
                return;
            }
        }
    }

    private static Map<Integer, RoomData> loadRooms() {
        Map<Integer, RoomData> result = new HashMap<>();
        try (var stream = HighlightRooms.class.getResourceAsStream("/assets/peterutils/rooms.json")) {
            if (stream == null) return result;
            var json = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonArray();
            for (var element : json) {
                var object = element.getAsJsonObject();
                var room = new RoomData(object.get("name").getAsString(), object.get("type").getAsString(), object.get("shape").getAsString());
                for (var core : object.getAsJsonArray("cores")) result.put(core.getAsInt(), room);
            }
        } catch (Exception exception) { PeterUtilsClient.LOGGER.error("Couldn't load highlight room database", exception); }
        return result;
    }
}
