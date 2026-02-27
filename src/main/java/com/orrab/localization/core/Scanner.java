package com.orrab.localization.core;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class Scanner {
  private Scanner() {}

  public static List<Path> scanGameFolder(Path gameDir, boolean focusOnly, int maxFileMb) throws IOException {
    var out = new ArrayList<Path>();
    var root = gameDir.toAbsolutePath().normalize();
    if (!Files.isDirectory(root)) return out;

    try (var walk = Files.walk(root)) {
      walk.filter(Files::isRegularFile).forEach(p -> {
        try {
          if (Safety.shouldExcludeByPath(p)) return;
          if (!Safety.isProbablyTextFile(p)) return;
          long size = Files.size(p);
          if (size > (long) maxFileMb * 1024L * 1024L) return;
          if (focusOnly && !Safety.pathHasFocusHint(p)) return;
          out.add(p);
        } catch (Exception ignored) {
        }
      });
    }

    out.sort(Comparator.comparing(a -> a.toString().toLowerCase()));
    return out;
  }
}

package com.orrab.localization.core;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class Scanner {
  private Scanner() {}

  public static List<Path> scanGameFolder(Path gameDir, boolean focusOnly, int maxFileMb) throws IOException {
    var out = new ArrayList<Path>();
    var root = gameDir.toAbsolutePath().normalize();
    if (!Files.isDirectory(root)) return out;

    try (var walk = Files.walk(root)) {
      walk.filter(Files::isRegularFile).forEach(p -> {
        try {
          if (Safety.shouldExcludeByPath(p)) return;
          if (!Safety.isProbablyTextFile(p)) return;
          long size = Files.size(p);
          if (size > (long) maxFileMb * 1024L * 1024L) return;
          if (focusOnly && !Safety.pathHasFocusHint(p)) return;
          out.add(p);
        } catch (Exception ignored) {
        }
      });
    }

    out.sort(Comparator.comparing(a -> a.toString().toLowerCase()));
    return out;
  }
}

