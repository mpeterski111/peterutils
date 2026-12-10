package com.peter.peterutils.general.fullbright;

import net.minecraft.client.renderer.state.LightmapRenderState;
import org.joml.Vector3f;

public final class FullbrightChecks {
    public static void main(String[] args) {
        var state = new LightmapRenderState();
        var ambient = new Vector3f(0.1f, 0.2f, 0.3f);
        state.ambientColor = ambient;
        state.darknessEffectScale = 0.8f;
        state.bossOverlayWorldDarkening = 0.4f;
        state.brightness = 0.35f;
        state.skyFactor = 0.25f;
        Fullbright.apply(state, false);
        check(state.ambientColor == ambient && state.darknessEffectScale == 0.8f, "disabled mode preserves vanilla lighting");
        Fullbright.apply(state, true);
        check(state.ambientColor.x() == 1 && state.ambientColor.y() == 1 && state.ambientColor.z() == 1,
            "enabled mode supplies full white ambient light");
        check(state.darknessEffectScale == 0 && state.bossOverlayWorldDarkening == 0, "darkening cannot hide fullbright");
        check(state.brightness == 0.35f && state.skyFactor == 0.25f, "gamma and world lighting factors remain unchanged");
        state.ambientColor = ambient;
        state.darknessEffectScale = 0.8f;
        state.bossOverlayWorldDarkening = 0.4f;
        Fullbright.apply(state, false);
        check(state.ambientColor == ambient && state.bossOverlayWorldDarkening == 0.4f, "vanilla extraction remains intact after disabling");
        System.out.println("Fullbright enabled/disabled lightmap and unchanged brightness checks passed.");
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
