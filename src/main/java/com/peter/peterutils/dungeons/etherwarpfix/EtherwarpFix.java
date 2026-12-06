package com.peter.peterutils.dungeons.etherwarpfix;

import com.carnage.modernui.core.GuiModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.BlockHitResult;

import java.util.Locale;
import java.util.Set;

public final class EtherwarpFix {
    private static final Set<String> BLOCKED_INTERACTIONS = Set.of(
            "crafting_table",
            "hopper",
            "furnace",
            "blast_furnace",
            "smoker",
            "cauldron",
            "water_cauldron",
            "lava_cauldron",
            "powder_snow_cauldron",
            "enchanting_table",
            "anvil",
            "chipped_anvil",
            "damaged_anvil",
            "brewing_stand",
            "beacon",
            "dispenser",
            "dropper",
            "note_block",
            "jukebox",
            "loom",
            "cartography_table",
            "stonecutter",
            "grindstone",
            "smithing_table",
            "composter"
    );

    private EtherwarpFix() {
    }

    public static GuiModule module() {
        return new GuiModule(
                "etherwarp-fix",
                "Etherwarp Fix",
                "Etherwarp onto workstations without opening or using them.",
                "Dungeon",
                false,
                () -> EtherwarpFixConfig.get().enabled,
                enabled -> {
                    EtherwarpFixConfig.get().enabled = enabled;
                    EtherwarpFixConfig.get().save();
                }
        );
    }

    public static boolean shouldSkipBlockInteraction(
            LocalPlayer player,
            InteractionHand hand,
            BlockHitResult hit
    ) {
        Minecraft client = Minecraft.getInstance();

        if (!EtherwarpFixConfig.get().enabled
                || client.level == null
                || player == null
                || player != client.player
                || player.isSpectator()
                || hand != InteractionHand.MAIN_HAND
                || hit == null
                || !isHypixel(client)) {
            return false;
        }

        if (!isEtherwarpUse(player)) {
            return false;
        }

        var state = client.level.getBlockState(hit.getBlockPos());

        String blockId = BuiltInRegistries.BLOCK
                .getKey(state.getBlock())
                .getPath();

        return shouldSkipBlock(blockId, state.getMenuProvider(client.level, hit.getBlockPos()) != null);
    }

    static boolean shouldSkipBlock(String blockId, boolean hasMenu) {
        // Preserve dungeon secrets and normal chest interactions.
        if (blockId.equals("lever")
                || blockId.equals("chest")
                || blockId.endsWith("_chest")
                || blockId.endsWith("_button")
                || blockId.endsWith("_skull")
                || blockId.endsWith("_head")) {
            return false;
        }

        return BLOCKED_INTERACTIONS.contains(blockId) || hasMenu;
    }

    private static boolean isEtherwarpUse(LocalPlayer player) {
        CustomData customData = player.getMainHandItem()
                .get(DataComponents.CUSTOM_DATA);

        if (customData == null) {
            return false;
        }

        return isEtherwarpItem(customData.copyTag(), player.isShiftKeyDown());
    }

    static boolean isEtherwarpItem(CompoundTag root, boolean sneaking) {
        var attributes = root.getCompound("ExtraAttributes")
                .orElse(root);

        String id = attributes.getString("id")
                .orElseGet(() -> root.getString("id").orElse(""));

        if ("ETHERWARP_CONDUIT".equals(id)) {
            return true;
        }

        boolean teleportWeapon =
                "ASPECT_OF_THE_VOID".equals(id)
                        || "ASPECT_OF_THE_END".equals(id);

        boolean etherwarpUpgrade =
                attributes.getInt("ethermerge").orElse(0) == 1
                        || root.getInt("ethermerge").orElse(0) == 1;

        return teleportWeapon
                && etherwarpUpgrade
                && sneaking;
    }

    private static boolean isHypixel(Minecraft client) {
        var server = client.getCurrentServer();

        if (server == null) {
            return false;
        }

        String host = server.ip.strip()
                .toLowerCase(Locale.ROOT)
                .split(":", 2)[0];

        return host.equals("hypixel.net")
                || host.endsWith(".hypixel.net");
    }
}
