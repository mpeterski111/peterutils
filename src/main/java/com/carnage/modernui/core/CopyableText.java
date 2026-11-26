package com.carnage.modernui.core;

import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Deque;

/** Text hit regions from the current frame, including scroll clipping. */
public final class CopyableText {
   private record Region(String text, float left, float top, float right, float bottom) { }
   private final List<Region> regions = new ArrayList<>();
   private final Deque<float[]> clips = new ArrayDeque<>();

   public void clear() { regions.clear(); clips.clear(); }

   public void pushClip(float x, float y, float width, float height) {
      float[] parent = clips.peek();
      clips.push(new float[]{parent == null ? x : Math.max(x, parent[0]),
         parent == null ? y : Math.max(y, parent[1]),
         parent == null ? x + width : Math.min(x + width, parent[2]),
         parent == null ? y + height : Math.min(y + height, parent[3])});
   }

   public void popClip() { clips.pop(); }

   public void add(String text, float x, float y, float width, float height) {
      float[] clip = clips.peek();
      float left = clip == null ? x : Math.max(x, clip[0]);
      float top = clip == null ? y : Math.max(y, clip[1]);
      float right = clip == null ? x + width : Math.min(x + width, clip[2]);
      float bottom = clip == null ? y + height : Math.min(y + height, clip[3]);
      if (text != null && !text.isEmpty() && right > left && bottom > top)
         regions.add(new Region(text, left, top, right, bottom));
   }

   public String at(float x, float y) {
      for (int i = regions.size() - 1; i >= 0; i--) {
         Region region = regions.get(i);
         if (x >= region.left && x < region.right && y >= region.top && y < region.bottom)
            return region.text;
      }
      return null;
   }
}
