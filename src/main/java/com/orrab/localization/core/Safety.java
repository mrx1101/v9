package com.orrab.localization.core;

import java.nio.file.Path;
import java.util.Set;
import java.util.regex.Pattern;

public final class Safety {
  private Safety() {}

  public static final Set<String> TEXT_EXTS = Set.of(
      ".json", ".txt", ".csv", ".tsv", ".ini", ".cfg", ".xml", ".yaml", ".yml"
  );

  public static final Set<String> EXCLUDED_EXTS = Set.of(
      ".dll", ".exe", ".pdb", ".cs", ".cpp", ".h", ".asm",
      ".so", ".dylib", ".jar", ".class",
      ".unity3d", ".bundle", ".assets", ".ress", ".resource",
      ".mp3", ".wav", ".ogg", ".png", ".jpg", ".jpeg", ".webp", ".gif",
      ".mp4", ".mkv", ".avi", ".zip", ".7z", ".rar"
  );

  public static final Set<String> EXCLUDED_DIR_PARTS = Set.of(
      "mono", "monobleedingedge", "managed", "plugins", "bepinex", "mod", "mods", "il2cpp"
  );

  public static final Set<String> FOCUS_DIR_HINTS = Set.of(
      "streamingassets", "localization", "i18n", "lang", "language", "texts", "text",
      "dialog", "dialogue", "ui", "menu", "settings"
  );

  public static final Pattern PLACEHOLDER_RE = Pattern.compile(
      "(\\{[^{}]+\\}|%[sdif]|%\\([^)]+\\)s|\\$\\{[^}]+\\}|\\[[^\\]]+\\])"
  );

  public static boolean isProbablyTextFile(Path p) {
    var name = p.getFileName().toString().toLowerCase();
    var ext = extOf(name);
    if (EXCLUDED_EXTS.contains(ext)) return false;
    return TEXT_EXTS.contains(ext);
  }

  public static boolean shouldExcludeByPath(Path p) {
    for (Path part : p) {
      var s = part.toString().toLowerCase();
      if (EXCLUDED_DIR_PARTS.contains(s)) return true;
    }
    return false;
  }

  public static boolean pathHasFocusHint(Path p) {
    for (Path part : p) {
      var s = part.toString().toLowerCase();
      if (FOCUS_DIR_HINTS.contains(s)) return true;
    }
    return false;
  }

  public static boolean shouldTranslateText(String text) {
    if (text == null) return false;
    var s = text.trim();
    if (s.isEmpty()) return false;
    var lower = s.toLowerCase();
    if (lower.startsWith("system") || lower.startsWith("internal")) return false;
    if (s.length() > 2200) return false;
    int letters = 0;
    for (int i = 0; i < s.length(); i++) {
      if (Character.isLetter(s.charAt(i))) letters++;
    }
    if (letters == 0) return false;
    if (s.contains("\n")) {
      long nl = s.chars().filter(ch -> ch == '\n').count();
      if (nl > 6) return false;
    }
    if (s.length() > 80 && (s.contains("==") || s.contains("!=") || s.contains("{") || s.contains("}") || s.contains(";"))) {
      return false;
    }
    return true;
  }

  public static boolean isMenuOrSettingsLike(String key, Path path) {
    var k = (key == null ? "" : key).toLowerCase();
    if (k.contains("menu") || k.contains("mainmenu") || k.contains("settings") || k.contains("option") || k.contains("options")
        || k.contains("ui") || k.contains("button")) return true;
    var p = path.toString().toLowerCase();
    return p.contains("menu") || p.contains("settings") || p.contains("ui");
  }

  public static boolean isDialogueLike(String key, Path path) {
    var k = (key == null ? "" : key).toLowerCase();
    if (k.contains("dialog") || k.contains("dialogue") || k.contains("subtitle") || k.contains("npc")
        || k.contains("quest") || k.contains("hint") || k.contains("tutorial")) return true;
    var p = path.toString().toLowerCase();
    return p.contains("dialog") || p.contains("subtitle");
  }

  public static boolean fileIsFocus(Path path) {
    var p = path.toString().toLowerCase();
    return p.contains("menu") || p.contains("settings") || p.contains("dialog") || p.contains("subtitle")
        || p.contains("ui") || p.contains("localiz") || p.contains("lang");
  }

  public static String keepPlaceholders(String src, String translated) {
    if (src == null || translated == null) return translated;
    var srcM = PLACEHOLDER_RE.matcher(src);
    var trM = PLACEHOLDER_RE.matcher(translated);

    var srcTokens = new java.util.ArrayList<String>();
    while (srcM.find()) srcTokens.add(srcM.group(1));
    if (srcTokens.isEmpty()) return translated;

    var trTokens = new java.util.ArrayList<String>();
    while (trM.find()) trTokens.add(trM.group(1));
    if (trTokens.equals(srcTokens)) return translated;

    final int[] idx = {0};
    return PLACEHOLDER_RE.matcher(translated).replaceAll(_m -> {
      if (idx[0] >= srcTokens.size()) return _m.group(1);
      return java.util.regex.Matcher.quoteReplacement(srcTokens.get(idx[0]++));
    });
  }

  public static String extOf(String filenameLower) {
    int i = filenameLower.lastIndexOf('.');
    if (i < 0) return "";
    return filenameLower.substring(i);
  }
}

package com.orrab.localization.core;

import java.nio.file.Path;
import java.util.Set;
import java.util.regex.Pattern;

public final class Safety {
  private Safety() {}

  public static final Set<String> TEXT_EXTS = Set.of(
      ".json", ".txt", ".csv", ".tsv", ".ini", ".cfg", ".xml", ".yaml", ".yml"
  );

  public static final Set<String> EXCLUDED_EXTS = Set.of(
      ".dll", ".exe", ".pdb", ".cs", ".cpp", ".h", ".asm",
      ".so", ".dylib", ".jar", ".class",
      ".unity3d", ".bundle", ".assets", ".ress", ".resource",
      ".mp3", ".wav", ".ogg", ".png", ".jpg", ".jpeg", ".webp", ".gif",
      ".mp4", ".mkv", ".avi", ".zip", ".7z", ".rar"
  );

  public static final Set<String> EXCLUDED_DIR_PARTS = Set.of(
      "mono", "monobleedingedge", "managed", "plugins", "bepinex", "mod", "mods", "il2cpp"
  );

  public static final Set<String> FOCUS_DIR_HINTS = Set.of(
      "streamingassets", "localization", "i18n", "lang", "language", "texts", "text",
      "dialog", "dialogue", "ui", "menu", "settings"
  );

  public static final Pattern PLACEHOLDER_RE = Pattern.compile(
      "(\\{[^{}]+\\}|%[sdif]|%\\([^)]+\\)s|\\$\\{[^}]+\\}|\\[[^\\]]+\\])"
  );

  public static boolean isProbablyTextFile(Path p) {
    var name = p.getFileName().toString().toLowerCase();
    var ext = extOf(name);
    if (EXCLUDED_EXTS.contains(ext)) return false;
    return TEXT_EXTS.contains(ext);
  }

  public static boolean shouldExcludeByPath(Path p) {
    for (Path part : p) {
      var s = part.toString().toLowerCase();
      if (EXCLUDED_DIR_PARTS.contains(s)) return true;
    }
    return false;
  }

  public static boolean pathHasFocusHint(Path p) {
    for (Path part : p) {
      var s = part.toString().toLowerCase();
      if (FOCUS_DIR_HINTS.contains(s)) return true;
    }
    return false;
  }

  public static boolean shouldTranslateText(String text) {
    if (text == null) return false;
    var s = text.trim();
    if (s.isEmpty()) return false;
    var lower = s.toLowerCase();
    if (lower.startsWith("system") || lower.startsWith("internal")) return false;
    if (s.length() > 2200) return false;
    int letters = 0;
    for (int i = 0; i < s.length(); i++) {
      if (Character.isLetter(s.charAt(i))) letters++;
    }
    if (letters == 0) return false;
    if (s.contains("\n")) {
      long nl = s.chars().filter(ch -> ch == '\n').count();
      if (nl > 6) return false;
    }
    // skip code-ish lines
    if (s.length() > 80 && (s.contains("==") || s.contains("!=") || s.contains("{") || s.contains("}") || s.contains(";"))) {
      return false;
    }
    return true;
  }

  public static boolean isMenuOrSettingsLike(String key, Path path) {
    var k = (key == null ? "" : key).toLowerCase();
    if (k.contains("menu") || k.contains("mainmenu") || k.contains("settings") || k.contains("option") || k.contains("options")
        || k.contains("ui") || k.contains("button")) return true;
    var p = path.toString().toLowerCase();
    return p.contains("menu") || p.contains("settings") || p.contains("ui");
  }

  public static boolean isDialogueLike(String key, Path path) {
    var k = (key == null ? "" : key).toLowerCase();
    if (k.contains("dialog") || k.contains("dialogue") || k.contains("subtitle") || k.contains("npc")
        || k.contains("quest") || k.contains("hint") || k.contains("tutorial")) return true;
    var p = path.toString().toLowerCase();
    return p.contains("dialog") || p.contains("subtitle");
  }

  public static boolean fileIsFocus(Path path) {
    var p = path.toString().toLowerCase();
    return p.contains("menu") || p.contains("settings") || p.contains("dialog") || p.contains("subtitle")
        || p.contains("ui") || p.contains("localiz") || p.contains("lang");
  }

  public static String keepPlaceholders(String src, String translated) {
    if (src == null || translated == null) return translated;
    var srcM = PLACEHOLDER_RE.matcher(src);
    var trM = PLACEHOLDER_RE.matcher(translated);

    var srcTokens = new java.util.ArrayList<String>();
    while (srcM.find()) srcTokens.add(srcM.group(1));
    if (srcTokens.isEmpty()) return translated;

    var trTokens = new java.util.ArrayList<String>();
    while (trM.find()) trTokens.add(trM.group(1));
    if (trTokens.equals(srcTokens)) return translated;

    final int[] idx = {0};
    return PLACEHOLDER_RE.matcher(translated).replaceAll(_m -> {
      if (idx[0] >= srcTokens.size()) return _m.group(1);
      return java.util.regex.Matcher.quoteReplacement(srcTokens.get(idx[0]++));
    });
  }

  public static String extOf(String filenameLower) {
    int i = filenameLower.lastIndexOf('.');
    if (i < 0) return "";
    return filenameLower.substring(i);
  }
}

