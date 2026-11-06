package com.peter.peterutils.mixin.general.cosmetics;

import com.peter.peterutils.general.cosmetics.CosmeticsConfig;
import com.peter.peterutils.general.cosmetics.NickHider;
import net.minecraft.client.StringSplitter;
import net.minecraft.client.gui.Font;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Font.class)
public abstract class NickHiderFontMixin {
    @Shadow @Final private StringSplitter splitter;

    @ModifyVariable(method = {
        "prepareText(Ljava/lang/String;FFIZI)Lnet/minecraft/client/gui/Font$PreparedText;",
        "width(Ljava/lang/String;)I"
    }, at = @At("HEAD"), argsOnly = true)
    private String peterutils$hidePlainName(String text) {
        return NickHider.hide(text);
    }

    @ModifyVariable(method = {
        "prepareText(Lnet/minecraft/util/FormattedCharSequence;FFIZZI)Lnet/minecraft/client/gui/Font$PreparedText;",
        "width(Lnet/minecraft/util/FormattedCharSequence;)I"
    }, at = @At("HEAD"), argsOnly = true)
    private FormattedCharSequence peterutils$hideStyledName(FormattedCharSequence text) {
        return NickHider.hide(text);
    }

    @ModifyVariable(method = {
        "prepare8xTextOutline", "drawInBatch8xOutline"
    }, at = @At("HEAD"), argsOnly = true, require = 0)
    private FormattedCharSequence peterutils$hideOutlinedName(FormattedCharSequence text) {
        return NickHider.hide(text);
    }

    @Inject(method = "width(Lnet/minecraft/network/chat/FormattedText;)I", at = @At("HEAD"), cancellable = true)
    private void peterutils$measureHiddenName(FormattedText text, CallbackInfoReturnable<Integer> callback) {
        if (!CosmeticsConfig.get().nickHiderEnabled) return;
        FormattedCharSequence original = Language.getInstance().getVisualOrder(text);
        FormattedCharSequence hidden = NickHider.hide(original);
        if (hidden != original) callback.setReturnValue(Mth.ceil(splitter.stringWidth(hidden)));
    }
}
