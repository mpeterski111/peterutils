package com.peter.peterutils.general.cosmetics;

import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;

import java.util.List;

public final class MineconCape {
    private static final List<Cape> CAPES = List.of(
        new Cape("minecon_2011", "Minecon 2011"),
        new Cape("minecon_2012", "Minecon 2012"),
        new Cape("minecon_2013", "Minecon 2013"),
        new Cape("minecon_2015", "Minecon 2015"),
        new Cape("minecon_2016", "Minecon 2016"),
        new Cape("15th_anniversary", "15th Anniversary"),
        new Cape("aurora", "Aurora"),
        new Cape("bacon", "Bacon"),
        new Cape("birthday", "Birthday"),
        new Cape("builder", "Builder"),
        new Cape("cherry_blossom", "Cherry Blossom"),
        new Cape("cobalt", "Cobalt"),
        new Cape("common", "Common"),
        new Cape("copper", "Copper"),
        new Cape("crafter", "Crafter"),
        new Cape("db", "dB"),
        new Cape("document", "Document"),
        new Cape("follower_s", "Follower's"),
        new Cape("founder_s", "Founder's"),
        new Cape("hero", "Hero"),
        new Cape("home", "Home"),
        new Cape("julianclark", "JulianClark"),
        new Cape("mapmaker", "Realms Mapmaker"),
        new Cape("mcc_15th_year", "MCC 15th Year"),
        new Cape("menace", "Menace"),
        new Cape("migrator", "Migrator"),
        new Cape("millionth_sale", "Millionth Sale"),
        new Cape("minecraft_experience", "Minecraft Experience"),
        new Cape("moderator", "Mojira Moderator"),
        new Cape("mojang_cape_classic", "Mojang Cape (Classic)"),
        new Cape("mojang", "Mojang"),
        new Cape("mojang_office", "Mojang Office"),
        new Cape("mojang_studios", "Mojang Studios"),
        new Cape("moonlight_trail", "Moonlight Trail"),
        new Cape("mrmessiah", "MrMessiah"),
        new Cape("one_vanilla", "Vanilla"),
        new Cape("oxeye", "Oxeye"),
        new Cape("pan", "Pan"),
        new Cape("prismarine", "Prismarine"),
        new Cape("purple_heart", "Purple Heart"),
        new Cape("scrolls_champion", "Scrolls Champion"),
        new Cape("translator_chinese", "Translator (Chinese)"),
        new Cape("translator_japanese", "Translator (Japanese / cheapsh0t)"),
        new Cape("translator", "Translator"),
        new Cape("turtle", "Turtle"),
        new Cape("twisted", "Twisted"),
        new Cape("valentine", "Valentine"),
        new Cape("yearn", "Yearn"),
        new Cape("zombie_horse", "Zombie Horse")
    );
    public static final List<String> OPTIONS = CAPES.stream().map(Cape::name).toList();
    private static final List<ClientAsset.ResourceTexture> TEXTURES = CAPES.stream()
        .map(cape -> new ClientAsset.ResourceTexture(Identifier.parse("peterutils:capes/" + cape.id())))
        .toList();

    private MineconCape() { }

    public static String selectedName() {
        return CAPES.get(selectedIndex()).name();
    }

    public static void select(int index) {
        var config = CosmeticsConfig.get();
        config.mineconCape = CAPES.get(index).id();
        config.save();
    }

    private static int selectedIndex() {
        String stored = CosmeticsConfig.get().mineconCape;
        for (int index = 0; index < CAPES.size(); index++) {
            String id = CAPES.get(index).id();
            if (id.equals(stored) || id.equals("minecon_" + stored)) return index;
        }
        return OPTIONS.indexOf("Minecon 2016");
    }

    public static PlayerSkin apply(PlayerSkin skin) {
        return new PlayerSkin(skin.body(), TEXTURES.get(selectedIndex()),
            skin.elytra(), skin.model(), skin.secure());
    }

    private record Cape(String id, String name) { }
}
