package com.peter.peterutils.mixin.general.autoclicker;

import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reads the attack binding and queues clicks on that exact key mapping. */
@Mixin(KeyMapping.class)
public interface KeyMappingAccessor {

    @Accessor("key")
    com.mojang.blaze3d.platform.InputConstants.Key getBoundKey();

    @Accessor("clickCount")
    int getClickCount();

    @Accessor("clickCount")
    void setClickCount(int count);

}
