package com.peter.peterutils.mixin.general.autoclicker;

import com.peter.peterutils.general.autoclicker.AutoclickerClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Vanilla imposes an extra delay specifically after a "miss" (attacking
 * with nothing in range) that's separate from normal weapon cooldown: the
 * private field Minecraft#missTime (Mojmap: protected int missTime) is set
 * after a miss, and the private method Minecraft#startAttack() bails out
 * immediately - no swing, nothing - as long as missTime > 0. That's why
 * swinging at air feels slower than swinging at an entity: hitting a real
 * target doesn't trigger this penalty, only air/miss does.
 *
 * This mixin is a much smaller, safer target than the earlier LivingEntity
 * swing mixin: Minecraft is the single top-level client instance (there's
 * only ever one), and startAttack() only ever processes the LOCAL player's
 * own input - never anything to do with mobs, mining, or other entities.
 * No shared code path with block-breaking, unlike the LivingEntity#swing()
 * approach that broke mining last time.
 *
 * We inject at the HEAD of startAttack(), before its own missTime check,
 * and zero the field out - but only while Autoclicker is actively pulsing,
 * so manual play (including deliberately timing misses, if that matters to
 * anyone) is completely unaffected.
 *
 * NOTE: as with the previous mixin, field/method names are Mojang mappings
 * (Loom officialMojangMappings) for Minecraft 1.21.10, reasoned from the
 * 1.21.8 mappings.dev reference since I don't have your exact 1.21.10
 * decompiled sources. If Mixin fails to apply at launch, the error will
 * name the exact field/method it couldn't find - send it over and I'll
 * correct it.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftAttackMixin {

    @Shadow
    protected int missTime;

    @Inject(method = "startAttack()Z", at = @At("HEAD"))
    private void peterutils$bypassMissPenalty(CallbackInfoReturnable<Boolean> cir) {
        com.peter.peterutils.general.autoclicker.CpsCounter.recordAttack();
        if (!AutoclickerClient.isPulsing()) {
            return;
        }

        this.missTime = 0;
    }
}
