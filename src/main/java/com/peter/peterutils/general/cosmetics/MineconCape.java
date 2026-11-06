package com.peter.peterutils.general.cosmetics;

import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;

import java.util.List;

public final class MineconCape {
    public static final List<String> YEARS = List.of("2011", "2012", "2013", "2015", "2016");
    private static final List<ClientAsset.ResourceTexture> TEXTURES = YEARS.stream()
        .map(year -> new ClientAsset.ResourceTexture(Identifier.parse("peterutils:capes/minecon_" + year)))
        .toList();

    private MineconCape() { }

    public static String selectedYear() {
        String year = CosmeticsConfig.get().mineconCape;
        return year != null && YEARS.contains(year) ? year : "2016";
    }

    public static PlayerSkin apply(PlayerSkin skin) {
        return new PlayerSkin(skin.body(), TEXTURES.get(YEARS.indexOf(selectedYear())),
            skin.elytra(), skin.model(), skin.secure());
    }
}
