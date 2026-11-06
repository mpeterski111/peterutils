package com.carnage.modernui.input;

import java.util.HashMap;
import java.util.Map;

/**
 * Fallback key-name table for the demo and headless previews.
 *
 * <p>Minecraft 1.8.9 and modern Minecraft each have their own key-name source;
 * their adapters should implement {@link KeyNames} directly and are not limited
 * to this small table.</p>
 */
public final class BasicKeyNames implements KeyNames {
   public static final BasicKeyNames INSTANCE = new BasicKeyNames();
   private final Map<Integer, String> names = new HashMap<Integer, String>();

   private BasicKeyNames() {
      String[] digits = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "0"};
      for (int index = 0; index < digits.length; index++) {
         this.names.put(2 + index, digits[index]);
      }

      this.names.put(1, "ESC");
      this.names.put(14, "BACK");
      this.names.put(15, "TAB");
      this.names.put(28, "ENTER");
      this.names.put(29, "LCTRL");
      this.names.put(42, "LSHIFT");
      this.names.put(54, "RSHIFT");
      this.names.put(56, "LALT");
      this.names.put(57, "SPACE");
      this.names.put(58, "CAPS");
      this.names.put(199, "HOME");
      this.names.put(200, "UP");
      this.names.put(201, "PAGEUP");
      this.names.put(203, "LEFT");
      this.names.put(205, "RIGHT");
      this.names.put(207, "END");
      this.names.put(208, "DOWN");
      this.names.put(209, "PAGEDOWN");
      this.names.put(210, "INSERT");
      this.names.put(211, "DELETE");

      String[] letterRowOne = {"Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P"};
      for (int index = 0; index < letterRowOne.length; index++) {
         this.names.put(16 + index, letterRowOne[index]);
      }

      String[] letterRowTwo = {"A", "S", "D", "F", "G", "H", "J", "K", "L"};
      for (int index = 0; index < letterRowTwo.length; index++) {
         this.names.put(30 + index, letterRowTwo[index]);
      }

      String[] letterRowThree = {"Z", "X", "C", "V", "B", "N", "M"};
      for (int index = 0; index < letterRowThree.length; index++) {
         this.names.put(44 + index, letterRowThree[index]);
      }
   }

   public String name(int keyCode) {
      String value = this.names.get(keyCode);
      return value == null ? "Key " + keyCode : value;
   }
}
