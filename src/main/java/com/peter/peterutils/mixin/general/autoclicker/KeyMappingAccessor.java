package com.peter.peterutils.mixin.general.autoclicker;

import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Exposes KeyMapping's private clickCount field directly, bypassing the
 * static KeyMapping.click(Key) lookup (which depends on
 * KeyBindingHelper.getBoundKeyOf() resolving to exactly the right entry in
 * KeyMapping's internal ALL map - a static Map<String, KeyMapping> keyed by
 * name, not by key code, so the lookup path is more indirect than it might
 * seem). Directly incrementing clickCount on the exact KeyMapping instance
 * we already have (client.options.keyAttack) removes that indirection
 * entirely. This is a plain accessor mixin - no injected logic, just a
 * generated getter/setter for an existing field - which is about as safe
 * and standard as Mixin usage gets.
 */
@Mixin(KeyMapping.class)
public interface KeyMappingAccessor {

    @Accessor("clickCount")
    int getClickCount();

    @Accessor("clickCount")
    void setClickCount(int clickCount);
}
