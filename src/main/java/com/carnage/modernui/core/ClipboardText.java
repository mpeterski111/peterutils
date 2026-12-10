package com.carnage.modernui.core;

import java.util.function.Predicate;

/** Single-line clipboard input, clipped without splitting a Unicode character. */
public final class ClipboardText {
   private ClipboardText() { }

   public static String clean(String text, int limit, Predicate<Character> allowed) {
      if (text == null || limit <= 0) { return ""; }
      String plain = text.replaceAll("(?i)§[0-9a-fk-orx]", "");
      StringBuilder result = new StringBuilder();
      for (int offset = 0; offset < plain.length();) {
         int codePoint = plain.codePointAt(offset);
         offset += Character.charCount(codePoint);
         if (codePoint == '\n' || codePoint == '\r' || codePoint == '\t' || Character.isSpaceChar(codePoint)) codePoint = ' ';
         if (Character.isISOControl(codePoint) || codePoint == '§') { continue; }
         char[] characters = Character.toChars(codePoint);
         boolean accepts = true;
         for (char character : characters) accepts &= allowed.test(character);
         if (!accepts) { continue; }
         if (result.length() + characters.length > limit) { break; }
         result.append(characters);
      }
      return result.toString();
   }
}
