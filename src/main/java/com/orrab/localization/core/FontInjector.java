package com.orrab.localization.core;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class FontInjector {
  private FontInjector() {}

  public static void tryInjectFont(Path gameDir, Path backupDir, String fontName, Pipeline.Listener l) throws IOException {
    var fontFile = findFontAsset(fontName);
    if (fontFile == null) throw new IOException("Font not found in assets/fonts: " + fontName);

    l.onLog("[FONT] Using: " + fontFile);
    var targets = findFontTargets(gameDir);
    if (targets.isEmpty()) {
      l.onLog("[FONT] No target .ttf/.otf found to replace (skipped).");
      return;
    }

    for (Path t : targets) {
      var rel = gameDir.relativize(t.toAbsolutePath().normalize());
      var bkp = backupDir.resolve("original_fonts").resolve(rel);
      Files.createDirectories(bkp.getParent());
      if (!Files.exists(bkp)) Files.copy(t, bkp, StandardCopyOption.COPY_ATTRIBUTES);
      Files.copy(fontFile, t, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
      l.onLog("[FONT] Replaced: " + rel);
    }
  }

  private static Path findFontAsset(String fontName) {
    var root = Path.of(System.getProperty("user.dir")).resolve("assets").resolve("fonts");
    if (!Files.isDirectory(root)) return null;
    String wanted = (fontName == null ? "" : fontName).toLowerCase(Locale.ROOT).replace(" ", "");
    try (var s = Files.list(root)) {
      return s
          .filter(p -> {
            var n = p.getFileName().toString().toLowerCase(Locale.ROOT).replace(" ", "");
            return (n.endsWith(".ttf") || n.endsWith(".otf")) && n.contains(wanted);
          })
          .findFirst()
          .orElse(null);
    } catch (Exception e) {
      return null;
    }
  }

  private static List<Path> findFontTargets(Path gameDir) throws IOException {
    var hits = new ArrayList<Path>();
    var root = gameDir.toAbsolutePath().normalize();
    try (var walk = Files.walk(root)) {
      walk.filter(Files::isRegularFile).forEach(p -> {
        var low = p.toString().toLowerCase(Locale.ROOT);
        if (!(low.endsWith(".ttf") || low.endsWith(".otf"))) return;
        if (!(low.contains("streamingassets") || low.contains("localization") || low.contains("\\ui\\") || low.contains("/ui/")
            || low.contains("font") || low.contains("fonts"))) return;
        hits.add(p);
      });
    }
    hits.sort(Comparator.comparing(a -> a.toString().toLowerCase(Locale.ROOT)));
    return hits.size() > 25 ? hits.subList(0, 25) : hits;
  }
}

package com.orrab.localization.core;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class FontInjector {
  private FontInjector() {}

  public static void tryInjectFont(Path gameDir, Path backupDir, String fontName, Pipeline.Listener l) throws IOException {
    var fontFile = findFontAsset(fontName);
    if (fontFile == null) throw new IOException("Font not found in assets/fonts: " + fontName);

    l.onLog("[FONT] Using: " + fontFile);
    var targets = findFontTargets(gameDir);
    if (targets.isEmpty()) {
      l.onLog("[FONT] No target .ttf/.otf found to replace (skipped).");
      return;
    }

    for (Path t : targets) {
      var rel = gameDir.relativize(t.toAbsolutePath().normalize());
      var bkp = backupDir.resolve("original_fonts").resolve(rel);
      Files.createDirectories(bkp.getParent());
      if (!Files.exists(bkp)) Files.copy(t, bkp, StandardCopyOption.COPY_ATTRIBUTES);
      Files.copy(fontFile, t, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
      l.onLog("[FONT] Replaced: " + rel);
    }
  }

  private static Path findFontAsset(String fontName) {
    var root = Path.of(System.getProperty("user.dir")).resolve("assets").resolve("fonts");
    if (!Files.isDirectory(root)) return null;
    String wanted = (fontName == null ? "" : fontName).toLowerCase(Locale.ROOT).replace(" ", "");
    try (var s = Files.list(root)) {
      return s
          .filter(p -> {
            var n = p.getFileName().toString().toLowerCase(Locale.ROOT).replace(" ", "");
            return (n.endsWith(".ttf") || n.endsWith(".otf")) && n.contains(wanted);
          })
          .findFirst()
          .orElse(null);
    } catch (Exception e) {
      return null;
    }
  }

  private static List<Path> findFontTargets(Path gameDir) throws IOException {
    var hits = new ArrayList<Path>();
    var root = gameDir.toAbsolutePath().normalize();
    try (var walk = Files.walk(root)) {
      walk.filter(Files::isRegularFile).forEach(p -> {
        var low = p.toString().toLowerCase(Locale.ROOT);
        if (!(low.endsWith(".ttf") || low.endsWith(".otf"))) return;
        if (!(low.contains("streamingassets") || low.contains("localization") || low.contains("\\ui\\") || low.contains("/ui/")
            || low.contains("font") || low.contains("fonts"))) return;
        hits.add(p);
      });
    }
    hits.sort(Comparator.comparing(a -> a.toString().toLowerCase(Locale.ROOT)));
    return hits.size() > 25 ? hits.subList(0, 25) : hits;
  }
}

