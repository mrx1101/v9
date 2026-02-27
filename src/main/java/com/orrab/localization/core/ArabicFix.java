package com.orrab.localization.core;

import com.ibm.icu.text.ArabicShaping;
import com.ibm.icu.text.ArabicShapingException;
import com.ibm.icu.text.Bidi;

public final class ArabicFix {
  private ArabicFix() {}

  public static boolean containsArabic(String s) {
    if (s == null) return false;
    for (int i = 0; i < s.length(); i++) {
      int o = s.charAt(i);
      if ((0x0600 <= o && o <= 0x06FF) || (0x0750 <= o && o <= 0x077F) || (0x08A0 <= o && o <= 0x08FF)) {
        return true;
      }
    }
    return false;
  }

  public static String shapeArabic(String s, boolean enabled) {
    if (!enabled || s == null || s.trim().isEmpty()) return s;
    try {
      var shaper = new ArabicShaping(
          ArabicShaping.LETTERS_SHAPE | ArabicShaping.TEXT_DIRECTION_LOGICAL
      );
      String shaped = shaper.shape(s);

      var bidi = new Bidi(shaped, Bidi.DIRECTION_DEFAULT_RIGHT_TO_LEFT);
      return bidi.writeReordered(Bidi.DO_MIRRORING);
    } catch (ArabicShapingException e) {
      return s;
    } catch (Exception e) {
      return s;
    }
  }
}

package com.orrab.localization.core;

import com.ibm.icu.text.ArabicShaping;
import com.ibm.icu.text.ArabicShapingException;
import com.ibm.icu.text.Bidi;

public final class ArabicFix {
  private ArabicFix() {}

  public static boolean containsArabic(String s) {
    if (s == null) return false;
    for (int i = 0; i < s.length(); i++) {
      int o = s.charAt(i);
      if ((0x0600 <= o && o <= 0x06FF) || (0x0750 <= o && o <= 0x077F) || (0x08A0 <= o && o <= 0x08FF)) {
        return true;
      }
    }
    return false;
  }

  public static String shapeArabic(String s, boolean enabled) {
    if (!enabled || s == null || s.trim().isEmpty()) return s;
    try {
      var shaper = new ArabicShaping(
          ArabicShaping.LETTERS_SHAPE | ArabicShaping.TEXT_DIRECTION_LOGICAL
      );
      String shaped = shaper.shape(s);

      var bidi = new Bidi(shaped, Bidi.DIRECTION_DEFAULT_RIGHT_TO_LEFT);
      return bidi.writeReordered(Bidi.DO_MIRRORING);
    } catch (ArabicShapingException e) {
      return s;
    } catch (Exception e) {
      return s;
    }
  }
}

