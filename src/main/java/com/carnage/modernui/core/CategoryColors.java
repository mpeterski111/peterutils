package com.carnage.modernui.core;

/** Category accent colours copied from the original Modern GUI badge treatment. */
public final class CategoryColors {
   private CategoryColors() {
   }

   public static int accent(String category) {
      String value = category == null ? "" : category;
      switch (value) {
         case "Combat":
            return -2057372;
         case "Inventory":
            return -11583008;
         case "Statistics":
         case "Stats":
            return -6598176;
         case "Client":
            return -11584374;
         case "Experimental":
            return -19664;
         default:
            return -8421505;
      }
   }
}
