package com.peter.peterutils.dungeons.etherwarpfix;

import com.google.gson.JsonParser;
import net.minecraft.nbt.CompoundTag;

import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.classfile.ClassFile;
import java.lang.classfile.instruction.InvokeInstruction;
import java.nio.charset.StandardCharsets;

public final class EtherwarpFixChecks {
    public static void main(String[] args) throws IOException {
        CompoundTag aotv = new CompoundTag();
        aotv.putString("id", "ASPECT_OF_THE_VOID");
        aotv.putByte("ethermerge", (byte) 1);
        check(EtherwarpFix.isEtherwarpItem(aotv, true), "upgraded AOTV with real byte-tag upgrade");
        check(!EtherwarpFix.isEtherwarpItem(aotv, false), "ordinary AOTV teleport does not block workstation use");
        aotv.putInt("ethermerge", 0);
        check(!EtherwarpFix.isEtherwarpItem(aotv, true), "unupgraded AOTV is unaffected");

        CompoundTag attributes = new CompoundTag();
        attributes.putString("id", "ASPECT_OF_THE_END");
        attributes.putBoolean("ethermerge", true);
        CompoundTag legacy = new CompoundTag();
        legacy.put("ExtraAttributes", attributes);
        check(EtherwarpFix.isEtherwarpItem(legacy, true), "nested ExtraAttributes and boolean upgrades work");
        check(!EtherwarpFix.isEtherwarpItem(legacy, false), "AOTE requires sneaking");
        CompoundTag conduit = new CompoundTag();
        conduit.putString("id", "ETHERWARP_CONDUIT");
        check(EtherwarpFix.isEtherwarpItem(conduit, false), "standalone conduit does not require sneaking");
        CompoundTag unrelated = new CompoundTag();
        unrelated.putString("id", "OTHER_SWORD");
        unrelated.putInt("ethermerge", 1);
        check(!EtherwarpFix.isEtherwarpItem(unrelated, true), "unrelated item IDs never activate the fix");

        for (String block : new String[]{"crafting_table", "hopper", "cauldron", "water_cauldron", "furnace", "anvil"})
            check(EtherwarpFix.shouldSkipBlock(block, false), "skip interactions with " + block);
        for (String block : new String[]{"chest", "trapped_chest", "ender_chest", "lever", "stone_button",
            "oak_button", "player_head", "player_wall_head", "skeleton_skull", "skeleton_wall_skull"})
            check(!EtherwarpFix.shouldSkipBlock(block, true), "preserve secret interactions with " + block);
        check(!EtherwarpFix.shouldSkipBlock("obsidian", false), "ordinary blocks are unaffected");
        check(EtherwarpFix.shouldSkipBlock("other_workstation", true), "other menu providers are handled");

        try (var stream = EtherwarpFixChecks.class.getResourceAsStream("/net/minecraft/client/multiplayer/MultiPlayerGameMode.class")) {
            check(stream != null, "Minecraft interaction class exists");
            var model = ClassFile.of().parse(stream.readAllBytes());
            check(model.methods().stream().anyMatch(method -> method.methodName().equalsString("useItemOn")
                && method.methodType().equalsString("(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;")),
                "mixin target matches this Minecraft version");
        }
        try (var stream = EtherwarpFixChecks.class.getResourceAsStream("/net/minecraft/client/Minecraft.class")) {
            check(stream != null, "Minecraft input class exists");
            var calls = ClassFile.of().parse(stream.readAllBytes()).methods().stream()
                .filter(method -> method.methodName().equalsString("startUseItem"))
                .flatMap(method -> method.code().stream()).flatMap(code -> code.elementStream())
                .filter(element -> element instanceof InvokeInstruction invoke
                    && invoke.owner().asInternalName().equals("net/minecraft/client/multiplayer/MultiPlayerGameMode"))
                .map(element -> ((InvokeInstruction) element).name().stringValue()).toList();
            check(calls.contains("useItemOn") && calls.contains("useItem"), "vanilla retains its held-item fallback after block use");
        }
        try (var stream = EtherwarpFixChecks.class.getResourceAsStream("/peterutils.mixins.json")) {
            check(stream != null, "mixin configuration is packaged");
            var entries = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
                .getAsJsonObject().getAsJsonArray("client");
            long count = entries.asList().stream().filter(entry -> entry.getAsString().equals("dungeons.etherwarpfix.EtherwarpFixMixin")).count();
            check(count == 1, "Etherwarp Fix mixin is registered exactly once");
        }
        System.out.println("Etherwarp Fix item, block exception, and interaction hook checks passed.");
    }

    private static void check(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }
}
