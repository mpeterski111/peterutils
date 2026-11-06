package com.carnage.modernui.core;

import java.util.HashMap;
import java.util.Map;

/**
 * Small hover transition used by the exported screens. The original GUI changes
 * hover colours immediately; this helper adds a short, deterministic fade without
 * changing layout or the palette.
 */
public final class HoverFade {
   private static final float SPEED = 12.0F;
   private final Map<String, Float> values = new HashMap<String, Float>();

   public float update(String key, boolean hovered, float deltaSeconds) {
      float target = hovered ? 1.0F : 0.0F;
      Float existing = this.values.get(key);
      float value = existing == null ? target : existing.floatValue();
      if (Math.abs(value - target) < 0.01F) {
         value = target;
      } else {
         value += (target - value) * Math.min(1.0F, Math.max(0.0F, deltaSeconds) * SPEED);
      }

      this.values.put(key, Float.valueOf(value));
      return value;
   }

   public float value(String key) {
      Float value = this.values.get(key);
      return value == null ? 0.0F : value.floatValue();
   }

   public void clear() {
      this.values.clear();
   }
}
