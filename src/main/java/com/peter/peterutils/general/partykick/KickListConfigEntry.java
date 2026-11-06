package com.peter.peterutils.general.partykick;

import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.network.chat.Component;

import java.util.Collections;

/**
 * Adds the kick-list string entry to an existing Cloth Config category.
 * Call from PeterUtilsConfigScreen.create(), same pattern as the other categories.
 */
public class KickListConfigEntry {
    public static void addTo(ConfigCategory category, ConfigEntryBuilder entries) {
        category.addEntry(
            entries.startStrList(Component.literal("Kick List (ign: reason)"), KickListManager.toStringList())
                .setDefaultValue(Collections.emptyList())
                .setTooltip(Component.literal("One entry per line, format: ign: reason"))
                .setSaveConsumer(KickListManager::fromStringList)
                .build()
        );
    }
}
