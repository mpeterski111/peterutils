package com.peter.peterutils.dungeons.invincibility;

import com.peter.peterutils.MinecraftGuiAccess;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import com.google.common.collect.ArrayListMultimap;
import com.peter.peterutils.PeterUtilsClient;
import com.peter.peterutils.PeterUtilsHudScreen;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Timings and activation messages adapted from Odin's Invincibility Timer.
 * Odin is BSD-3-Clause licensed; see THIRD_PARTY_NOTICES.md.
 */
public final class InvincibilityTimers {
    private static Object level;
    private static String procTitle;
    private static int procTitleTicks;
    private static final InvincibilityProcSequence PROC_SEQUENCE = new InvincibilityProcSequence();

    private InvincibilityTimers() { }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            syncLevel(client);
            if (client.player != null && client.player.isDeadOrDying()) PROC_SEQUENCE.reset();
            if (procTitleTicks > 0 && --procTitleTicks == 0) procTitle = null;
        });
    }

    private static void syncLevel(Minecraft client) {
        if (client.level == level) return;
        level = client.level;
        for (Type type : Type.values()) type.reset();
        procTitle = null;
        procTitleTicks = 0;
        PROC_SEQUENCE.reset();
    }

    public static void onServerTick() {
        if (!InvincibilityConfig.get().enabled) return;
        for (Type type : Type.values()) {
            boolean coolingDown = type.cooldownTicks > 0;
            type.tick();
            if (coolingDown && type.cooldownTicks == 0) PROC_SEQUENCE.ready(type.name());
        }
    }

    public static void onChat(String message) {
        Minecraft client = Minecraft.getInstance();
        if (!client.isSameThread()) return;
        syncLevel(client);
        InvincibilityConfig config = InvincibilityConfig.get();
        if (!config.enabled) return;
        String plain = message.replaceAll("§[0-9a-fk-orA-FK-OR]", "").trim();
        if (plain.startsWith("☠ You ")) {
            PROC_SEQUENCE.reset();
            return;
        }
        for (Type type : Type.values()) {
            if (type.pattern.matcher(plain).matches()) {
                type.proc();
                int procCount = PROC_SEQUENCE.proc(type.name());
                if (config.showTitle) {
                    procTitle = type.title;
                    procTitleTicks = 40;
                    var connection = client.getConnection();
                    if (connection != null) {
                        connection.sendCommand("pc " + type.itemName + " (" + procCount + "/3)");
                    }
                }
                return;
            }
        }
    }

    public static void render(GuiGraphicsExtractor graphics, Minecraft client) {
        var cfg = InvincibilityConfig.get();
        if (!cfg.enabled || client.player == null || MinecraftGuiAccess.hudHidden(client)
            || MinecraftGuiAccess.screen(client) instanceof PeterUtilsHudScreen) return;

        if (cfg.showTitle && procTitle != null && procTitleTicks > 0) {
            int screenWidth = client.getWindow().getGuiScaledWidth();
            int screenHeight = client.getWindow().getGuiScaledHeight();
            graphics.pose().pushMatrix();
            graphics.pose().translate(screenWidth / 2f, screenHeight / 2f);
            graphics.pose().scale(3f, 3f);
            graphics.centeredText(client.font, procTitle, 0, -client.font.lineHeight / 2, 0xFFFFFFFF);
            graphics.pose().popMatrix();
        }

        if (!PeterUtilsClient.isInDungeon()) return;
        int visible = 0;
        for (Type type : Type.values()) {
            if (!type.enabled(cfg) || (!cfg.showReady && type.activeTicks == 0 && type.cooldownTicks == 0)) continue;
            int y = visible++ * 16;
            graphics.pose().pushMatrix();
            graphics.pose().translate(cfg.hudX, cfg.hudY);
            graphics.pose().scale(Math.max(0.5f, Math.min(3f, cfg.scale)), Math.max(0.5f, Math.min(3f, cfg.scale)));
            graphics.item(type.icon, 0, y);
            String text;
            int color;
            if (type.activeTicks > 0) {
                text = seconds(type.activeTicks);
                color = 0xFFFFAA00;
            } else if (type.cooldownTicks > 0) {
                text = seconds(type.cooldownTicks);
                color = 0xFFFF5555;
            } else {
                text = "✔";
                color = 0xFF55FF55;
            }
            // Intentionally no equipped-mask purple line: the item/pet icon is the complete display.
            graphics.text(client.font, text, 18, y + 4, color, true);
            graphics.pose().popMatrix();
        }
    }

    private static String seconds(int ticks) {
        return String.format(Locale.ROOT, "%.2fs", ticks / 20f);
    }

    private enum Type {
        SPIRIT("Spirit", "Spirit Mask", "^Second Wind Activated! Your Spirit Mask saved your life!$", 60, 30,
            "9bbe721d7ad8ab965f08cbec0b834f779b5197f79da4aea3d13d253ece9dec2"),
        BONZO("Bonzo", "Bonzo Mask", "^Your (?:. )?Bonzo's Mask saved your life!$", 60, 180,
            "12716ecbf5b8da00b05f316ec6af61e8bd02805b21eb8e440151468dc656549c"),
        PHOENIX("Phoenix", "Phoenix Pet", "^Your Phoenix Pet saved you from certain death!$", 80, 60,
            "66b1b59bc890c9c97527787dde20600c8b86f6b9912d51a6bfcdb0e4c2aa3c97");

        final String title;
        final String itemName;
        final Pattern pattern;
        final int activeDuration;
        final int cooldownSeconds;
        final ItemStack icon;
        int activeTicks;
        int cooldownTicks;

        Type(String title, String itemName, String regex, int activeDuration, int cooldownSeconds, String textureHash) {
            this.title = title;
            this.itemName = itemName;
            this.pattern = Pattern.compile(regex);
            this.activeDuration = activeDuration;
            this.cooldownSeconds = cooldownSeconds;
            this.icon = skull(textureHash);
        }

        void proc() {
            activeTicks = activeDuration;
            cooldownTicks = cooldownSeconds * 20;
        }

        void tick() {
            if (activeTicks > 0) activeTicks--;
            if (cooldownTicks > 0) cooldownTicks--;
        }

        void reset() { activeTicks = cooldownTicks = 0; }

        boolean enabled(InvincibilityConfig cfg) {
            return switch (this) {
                case SPIRIT -> cfg.showSpirit;
                case BONZO -> cfg.showBonzo;
                case PHOENIX -> cfg.showPhoenix;
            };
        }
    }

    private static ItemStack skull(String hash) {
        ItemStack stack = new ItemStack(Items.PLAYER_HEAD);
        String json = "{\"textures\":{\"SKIN\":{\"url\":\"https://textures.minecraft.net/texture/" + hash + "\"}}}";
        String value = Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
        var properties = ArrayListMultimap.<String, Property>create();
        properties.put("textures", new Property("textures", value));
        GameProfile profile = new GameProfile(
            UUID.nameUUIDFromBytes(hash.getBytes(StandardCharsets.UTF_8)), "PeterUtils", new PropertyMap(properties));
        stack.set(DataComponents.PROFILE, ResolvableProfile.createResolved(profile));
        return stack;
    }
}
