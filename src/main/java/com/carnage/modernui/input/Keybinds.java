package com.carnage.modernui.input;

/** Key-code helpers shared by the portable settings controls. */
public final class Keybinds {
   public static final int NONE = 0;
   private static final int MOUSE_BASE = -100;

   private Keybinds() {
   }

   /** Encodes a mouse button in the same negative range Carnage used. */
   public static int mouse(int button) {
      return MOUSE_BASE - Math.max(0, button);
   }

   public static boolean isMouse(int code) {
      return code < 0;
   }

   public static int mouseButton(int code) {
      return -100 - code;
   }

   public static String display(int code, KeyNames names) {
      if (code == NONE) {
         return "none";
      }

      if (code < 0) {
         int button = mouseButton(code);
         switch (button) {
            case 0:
               return "Mouse L";
            case 1:
               return "Mouse R";
            case 2:
               return "Mouse M";
            default:
               return "Mouse " + (button + 1);
         }
      }

      String name = names == null ? null : names.name(code);
      return name == null || name.isEmpty() ? "Key " + code : name;
   }
}
