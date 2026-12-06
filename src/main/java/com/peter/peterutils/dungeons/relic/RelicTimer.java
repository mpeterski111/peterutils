package com.peter.peterutils.dungeons.relic;

import com.peter.peterutils.MinecraftGuiAccess;
import com.peter.peterutils.PeterUtilsClient;
import com.peter.peterutils.PeterUtilsHudScreen;
import com.peter.peterutils.general.autoclicker.CpsHud;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.sounds.SoundEvents;

import java.util.Locale;

// Spawn-timer logic adapted from NoammAddons M7Relics/F7Listener.
// Original author: Noamm9 and contributors. License: CC0-1.0.
public final class RelicTimer {
	private static final int SPAWN_TICKS = 61;

	private static ClientLevel trackedLevel;
	private static long serverTicks;
	private static long spawnAtTick = -1;

	private static boolean necronStarted;
	private static boolean necronDead;

	private RelicTimer() {}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(RelicTimer::syncWorld);
	}

	private static void syncWorld(Minecraft client) {
		if (trackedLevel == client.level) return;

		trackedLevel = client.level;
		serverTicks = 0;
		spawnAtTick = -1;
		necronStarted = false;
		necronDead = false;
	}

	public static void onChat(Minecraft client, String message) {
		syncWorld(client);

		if (!PeterUtilsClient.isMasterSeven(client)
				|| !PeterUtilsClient.isBossStarted()) {
			return;
		}

		String plain = message
				.replaceAll("(?i)§[0-9A-FK-OR]", "")
				.trim();

		if (plain.equals("[BOSS] Necron: ARGH!")) {
			necronStarted = true;
		}
	}

	public static void onSound(
			Minecraft client,
			ClientboundSoundPacket packet
	) {
		syncWorld(client);

		if (!necronStarted || necronDead) return;

		if (!SoundEvents.WITHER_HURT.location().equals(
				packet.getSound().value().location()
		)) {
			return;
		}

		if (packet.getVolume() != 15f) return;
		if (packet.getPitch() != 1f) return;

		necronDead = true;

		if (RelicConfig.get().timerEnabled
				&& PeterUtilsClient.isMasterSeven(client)) {
			spawnAtTick = serverTicks + SPAWN_TICKS;
		}
	}

	// Called by the existing server-tick hook.
	public static void onServerTick() {
		syncWorld(Minecraft.getInstance());
		serverTicks++;
	}

	public static void render(
			GuiGraphicsExtractor graphics,
			Minecraft client
	) {
		syncWorld(client);

		if (!RelicConfig.get().timerEnabled) return;
		if (client.player == null) return;
		if (MinecraftGuiAccess.hudHidden(client)) return;
		if (MinecraftGuiAccess.screen(client)
				instanceof PeterUtilsHudScreen) return;

		long remaining = spawnAtTick - serverTicks;
		if (remaining <= 0) return;

		String text = String.format(
				Locale.ROOT,
				"%.2f",
				remaining / 20.0
		);

		draw(
				graphics,
				client.font,
				text,
				hudX(graphics.guiWidth(), width(client.font, text)),
				hudY(graphics.guiHeight())
		);
	}

	// Methods below preserve compatibility with your HUD editor.

	public static String preview() {
		return "1.25";
	}

	public static float scale() {
		return Math.clamp(
				RelicConfig.get().timerScale,
				0.5f,
				3f
		);
	}

	public static int width(Font font, String text) {
		return (int) Math.ceil(font.width(text) * scale());
	}

	public static int height(Font font) {
		return (int) Math.ceil(font.lineHeight * scale());
	}

	public static int hudX(int screenWidth, int textWidth) {
		int configured = RelicConfig.get().timerX;

		int x = configured < 0
				? (screenWidth - textWidth) / 2
				: configured;

		return CpsHud.clampX(x, screenWidth, textWidth);
	}

	public static int hudY(int screenHeight) {
		return CpsHud.clampY(
				RelicConfig.get().timerY,
				screenHeight,
				height(Minecraft.getInstance().font)
		);
	}

	public static void draw(
			GuiGraphicsExtractor graphics,
			Font font,
			String text,
			int x,
			int y
	) {
		int color = 0xFF000000
				| (RelicConfig.get().timerTextRgb & 0xFFFFFF);

		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);
		graphics.pose().scale(scale(), scale());

		graphics.text(font, text, 0, 0, color, true);

		graphics.pose().popMatrix();
	}
}
