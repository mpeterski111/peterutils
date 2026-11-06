package com.peter.peterutils.mixin.f7.autoss;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
@Mixin(Minecraft.class)
public interface MinecraftUseAccessor {
    @Invoker("startUseItem") void peterutils$startUseItem();
}
