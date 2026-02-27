package com.orrab.localization.core;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public final class Pipeline {
  private Pipeline() {}

  public record OneClickConfig(
      Path gameDir,
      boolean focusOnly,
      boolean fixArabic,
      boolean injectFont,
      String fontName
  ) {}

  public interface Listener {
    void onStatus(String msg);
    void onLog(String msg);
    void onCurrentFile(String path);
    void onProgress(int current, int total, String fileName);
    void onDone(String msg);
  }

  public static void runOneClick(OneClickConfig cfg, Listener l) throws Exception {
    runOneClick(cfg, l, () -> false);
  }

  public interface CancellationToken {
    boolean isCancelled();
  }

  public static void runOneClick(OneClickConfig cfg, Listener l, CancellationToken token) throws Exception {
    Path gameDir = cfg.gameDir().toAbsolutePath().normalize();
    if (!Files.isDirectory(gameDir)) throw new IOException("Game folder not found: " + gameDir);

    Path backupDir = defaultBackupDir(gameDir);
    Files.createDirectories(backupDir);
    Path cachePath = backupDir.resolve("translation_cache.json");
    var tr = new Translator(cachePath);
    var om = new ObjectMapper();

    l.onStatus("Scanning files...");
    var candidates = Scanner.scanGameFolder(gameDir, cfg.focusOnly(), 8);
    if (candidates.isEmpty()) {
      l.onDone("No candidate text files found.");
      return;
    }
    l.onStatus("Found " + candidates.size() + " candidate files.");

    int total = candidates.size();
    int modified = 0;

    for (int i = 0; i < total; i++) {
      if (token != null && token.isCancelled()) {
        l.onDone("Cancelled. Backup: " + backupDir);
        tr.saveCache();
        return;
      }
      var p = candidates.get(i);
      l.onProgress(i + 1, total, p.getFileName().toString());
      l.onCurrentFile(p.toString());

      boolean changed;
      try {
        changed = processFile(p, gameDir, backupDir, tr, om, cfg);
      } catch (Exception e) {
        l.onLog("[WARN] Failed: " + p + " (" + e.getMessage() + ")");
        continue;
      }
      if (changed) modified++;
    }

    tr.saveCache();

    if (cfg.injectFont()) {
      l.onStatus("Font step (best-effort)...");
      try {
        FontInjector.tryInjectFont(gameDir, backupDir, cfg.fontName(), l);
      } catch (Exception e) {
        l.onLog("[WARN] Font injection skipped: " + e.getMessage());
      }
    }

    l.onDone("Done. Modified " + modified + " files. Backup: " + backupDir);
  }

  private static Path defaultBackupDir(Path gameDir) {
    var ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
    var parent = gameDir.getParent() == null ? gameDir : gameDir.getParent();
    return parent.resolve("_orrab_backup_" + ts);
  }

  private static boolean processFile(
      Path file,
      Path gameDir,
      Path backupDir,
      Translator tr,
      ObjectMapper om,
      OneClickConfig cfg
  ) throws Exception {
    String ext = Safety.extOf(file.getFileName().toString().toLowerCase());
    var tf = readTextBestEffort(file);
    String src = tf.text();

    Optional<String> maybe = switch (ext) {
      case ".json" -> processJson(file, src, tr, om, cfg);
      case ".csv" -> processCsv(file, src, tr, cfg, ',');
      case ".tsv" -> processCsv(file, src, tr, cfg, '\t');
      case ".ini", ".cfg" -> processIni(file, src, tr, cfg);
      case ".xml" -> processXml(file, src, tr, cfg);
      case ".txt", ".yaml", ".yml" -> processLinesIfFocus(file, src, tr, cfg);
      default -> Optional.empty();
    };

    if (maybe.isEmpty()) return false;
    String newText = maybe.get();
    if (newText.equals(src)) return false;

    backupOriginal(file, gameDir, backupDir);
    Files.writeString(file, newText, tf.charset());
    return true;
  }

  private static void backupOriginal(Path file, Path gameDir, Path backupDir) throws IOException {
    Path rel = gameDir.relativize(file.toAbsolutePath().normalize());
    Path dst = backupDir.resolve("originals").resolve(rel);
    Files.createDirectories(dst.getParent());
    if (!Files.exists(dst)) Files.copy(file, dst, StandardCopyOption.COPY_ATTRIBUTES);
  }

  private static boolean isTargetString(String key, Path path, String value) {
    if (!Safety.fileIsFocus(path)) {
      if (!(Safety.isMenuOrSettingsLike(key, path) || Safety.isDialogueLike(key, path))) return false;
    }
    return true;
  }

  private static Optional<String> processJson(Path file, String src, Translator tr, ObjectMapper om, OneClickConfig cfg) throws Exception {
    JsonNode root = om.readTree(src);
    var updates = new HashMap<String, String>();

    walkJsonStrings(root, "", (k, v) -> {
      if (!isTargetString(k, file, v)) return;
      if (!Safety.shouldTranslateText(v)) return;
      try {
        String out = tr.translateToArabic(v);
        out = Safety.keepPlaceholders(v, out);
        out = ArabicFix.shapeArabic(out, cfg.fixArabic());
        if (!Objects.equals(out, v)) updates.put(k, out);
      } catch (Exception ignored) {
      }
    });

    if (updates.isEmpty()) return Optional.empty();
    for (var e : updates.entrySet()) setJsonString(om, root, e.getKey(), e.getValue());
    String newText = om.writerWithDefaultPrettyPrinter().writeValueAsString(root);
    if (newText.equals(src)) return Optional.empty();
    return Optional.of(newText);
  }

  private static void walkJsonStrings(JsonNode node, String prefix, BiConsumer<String, String> cb) {
    if (node == null) return;
    if (node.isObject()) {
      node.fields().forEachRemaining(e -> {
        String kp = prefix.isEmpty() ? e.getKey() : prefix + "." + e.getKey();
        walkJsonStrings(e.getValue(), kp, cb);
      });
    } else if (node.isArray()) {
      int i = 0;
      for (JsonNode child : node) {
        walkJsonStrings(child, prefix + "[" + i + "]", cb);
        i++;
      }
    } else if (node.isTextual()) {
      cb.accept(prefix, node.asText());
    }
  }

  private static boolean setJsonString(ObjectMapper om, JsonNode root, String keyPath, String newValue) {
    if (keyPath == null || keyPath.isEmpty()) return false;
    JsonNode cur = root;
    var parts = keyPath.split("\\.(?![^\\[]*\\])");
    for (int i = 0; i < parts.length; i++) {
      var part = parts[i];
      var m = java.util.regex.Pattern.compile("([^\\[]+)(\\[(\\d+)\\])?").matcher(part);
      if (!m.matches()) return false;
      String name = m.group(1);
      String idx = m.group(3);

      if (cur == null || !cur.isObject()) return false;
      var obj = (ObjectNode) cur;
      var next = obj.get(name);
      if (next == null) return false;

      if (idx == null) {
        if (i == parts.length - 1) {
          if (next.isTextual()) {
            obj.put(name, newValue);
            return true;
          }
          return false;
        }
        cur = next;
      } else {
        if (!next.isArray()) return false;
        int j = Integer.parseInt(idx);
        var arr = (ArrayNode) next;
        if (j < 0 || j >= arr.size()) return false;
        if (i == parts.length - 1) {
          if (arr.get(j).isTextual()) {
            arr.set(j, om.getNodeFactory().textNode(newValue));
            return true;
          }
          return false;
        }
        cur = arr.get(j);
      }
    }
    return false;
  }

  private static Optional<String> processCsv(Path file, String src, Translator tr, OneClickConfig cfg, char delimiter) throws Exception {
    var reader = new StringReader(src);
    var format = CSVFormat.DEFAULT.builder().setDelimiter(delimiter).build();
    var parser = CSVParser.parse(reader, format);
    var records = parser.getRecords();

    boolean changed = false;
    var outRows = new ArrayList<List<String>>();

    int r = 0;
    for (CSVRecord rec : records) {
      var row = new ArrayList<String>();
      int c = 0;
      for (String cell : rec) {
        String key = "r" + r + "c" + c;
        String v = cell;
        if (isTargetString(key, file, v) && Safety.shouldTranslateText(v)) {
          try {
            String t = tr.translateToArabic(v);
            t = Safety.keepPlaceholders(v, t);
            t = ArabicFix.shapeArabic(t, cfg.fixArabic());
            if (!Objects.equals(t, v)) {
              v = t;
              changed = true;
            }
          } catch (Exception ignored) {
          }
        }
        row.add(v);
        c++;
      }
      outRows.add(row);
      r++;
    }

    if (!changed) return Optional.empty();

    var sw = new StringWriter();
    try (var printer = new CSVPrinter(sw, format)) {
      for (var row : outRows) printer.printRecord(row);
    }
    return Optional.of(sw.toString());
  }

  private static Optional<String> processIni(Path file, String src, Translator tr, OneClickConfig cfg) throws Exception {
    var lines = src.split("\\R", -1);
    boolean changed = false;
    var out = new StringBuilder();

    for (int i = 0; i < lines.length; i++) {
      String line = lines[i];
      String trimmed = line.trim();
      if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith(";") || trimmed.startsWith("[")) {
        out.append(line);
      } else if (trimmed.contains("=")) {
        int eq = line.indexOf('=');
        String left = line.substring(0, eq);
        String right = line.substring(eq + 1).trim();
        String key = left.trim();
        String newRight = right;
        if (isTargetString(key, file, right) && Safety.shouldTranslateText(right)) {
          try {
            String t = tr.translateToArabic(right);
            t = Safety.keepPlaceholders(right, t);
            t = ArabicFix.shapeArabic(t, cfg.fixArabic());
            if (!Objects.equals(t, right)) {
              newRight = t;
              changed = true;
            }
          } catch (Exception ignored) {
          }
        }
        out.append(left).append("=").append(newRight);
      } else {
        out.append(line);
      }
      if (i < lines.length - 1) out.append("\n");
    }

    if (!changed) return Optional.empty();
    return Optional.of(out.toString());
  }

  private static Optional<String> processXml(Path file, String src, Translator tr, OneClickConfig cfg) throws Exception {
    var dbf = DocumentBuilderFactory.newInstance();
    dbf.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
    var db = dbf.newDocumentBuilder();
    Document doc = db.parse(new org.xml.sax.InputSource(new StringReader(src)));

    boolean[] changed = {false};
    walkXml(doc.getDocumentElement(), (key, val, node, attrName) -> {
      if (!isTargetString(key, file, val)) return;
      if (!Safety.shouldTranslateText(val)) return;
      try {
        String t = tr.translateToArabic(val);
        t = Safety.keepPlaceholders(val, t);
        t = ArabicFix.shapeArabic(t, cfg.fixArabic());
        if (!Objects.equals(t, val)) {
          if (attrName != null) ((Element) node).setAttribute(attrName, t);
          else node.setTextContent(t);
          changed[0] = true;
        }
      } catch (Exception ignored) {
      }
    });

    if (!changed[0]) return Optional.empty();

    var tf = TransformerFactory.newInstance().newTransformer();
    tf.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "no");
    tf.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
    tf.setOutputProperty(OutputKeys.INDENT, "yes");
    var sw = new StringWriter();
    tf.transform(new DOMSource(doc), new StreamResult(sw));
    return Optional.of(sw.toString());
  }

  private interface XmlStringConsumer {
    void accept(String key, String value, Node node, String attrName);
  }

  private static void walkXml(Element root, XmlStringConsumer cb) {
    if (root == null) return;

    var attrs = root.getAttributes();
    for (int i = 0; i < attrs.getLength(); i++) {
      var a = attrs.item(i);
      cb.accept(pathOf(root) + "@" + a.getNodeName(), a.getNodeValue(), root, a.getNodeName());
    }

    var text = root.getTextContent();
    if (text != null && !text.trim().isEmpty() && root.getChildNodes().getLength() == 1) {
      cb.accept(pathOf(root) + "#text", text, root, null);
    }

    NodeList children = root.getChildNodes();
    for (int i = 0; i < children.getLength(); i++) {
      Node n = children.item(i);
      if (n instanceof Element e) walkXml(e, cb);
    }
  }

  private static String pathOf(Node n) {
    var parts = new ArrayList<String>();
    Node cur = n;
    while (cur != null && cur.getNodeType() == Node.ELEMENT_NODE) {
      parts.add(cur.getNodeName());
      cur = cur.getParentNode();
    }
    Collections.reverse(parts);
    return "/" + String.join("/", parts);
  }

  private static Optional<String> processLinesIfFocus(Path file, String src, Translator tr, OneClickConfig cfg) throws Exception {
    if (!Safety.fileIsFocus(file)) return Optional.empty();
    var lines = src.split("\\R", -1);
    boolean changed = false;
    var out = new StringBuilder();

    for (int i = 0; i < lines.length; i++) {
      String line = lines[i];
      String trimmed = line.trim();
      if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith(";") || trimmed.startsWith("//")) {
        out.append(line);
      } else if (Safety.shouldTranslateText(trimmed)) {
        try {
          String t = tr.translateToArabic(trimmed);
          t = Safety.keepPlaceholders(trimmed, t);
          t = ArabicFix.shapeArabic(t, cfg.fixArabic());
          if (!Objects.equals(t, trimmed)) {
            int prefixLen = line.length() - line.stripLeading().length();
            out.append(line.substring(0, prefixLen)).append(t);
            changed = true;
          } else out.append(line);
        } catch (Exception e) {
          out.append(line);
        }
      } else out.append(line);
      if (i < lines.length - 1) out.append("\n");
    }

    if (!changed) return Optional.empty();
    return Optional.of(out.toString());
  }

  private static TextFile readTextBestEffort(Path file) throws IOException {
    byte[] raw = Files.readAllBytes(file);
    Charset cs = detectCharset(raw);
    String text = new String(raw, cs);
    return new TextFile(text, cs);
  }

  private record TextFile(String text, Charset charset) {}

  private static Charset detectCharset(byte[] raw) {
    if (raw.length >= 3 && (raw[0] & 0xFF) == 0xEF && (raw[1] & 0xFF) == 0xBB && (raw[2] & 0xFF) == 0xBF)
      return StandardCharsets.UTF_8;
    if (raw.length >= 2 && (raw[0] & 0xFF) == 0xFF && (raw[1] & 0xFF) == 0xFE)
      return StandardCharsets.UTF_16LE;
    if (raw.length >= 2 && (raw[0] & 0xFF) == 0xFE && (raw[1] & 0xFF) == 0xFF)
      return StandardCharsets.UTF_16BE;
    try {
      var s = new String(raw, StandardCharsets.UTF_8);
      var back = s.getBytes(StandardCharsets.UTF_8);
      if (Math.abs(back.length - raw.length) <= 2) return StandardCharsets.UTF_8;
    } catch (Exception ignored) {
    }
    try {
      return Charset.forName("windows-1252");
    } catch (Exception ignored) {
      return StandardCharsets.UTF_8;
    }
  }

  @FunctionalInterface
  private interface BiConsumer<A, B> {
    void accept(A a, B b);
  }
}

package com.orrab.localization.core;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public final class Pipeline {
  private Pipeline() {}

  public record OneClickConfig(
      Path gameDir,
      boolean focusOnly,
      boolean fixArabic,
      boolean injectFont,
      String fontName
  ) {}

  public interface Listener {
    void onStatus(String msg);
    void onLog(String msg);
    void onCurrentFile(String path);
    void onProgress(int current, int total, String fileName);
    void onDone(String msg);
  }

  public static void runOneClick(OneClickConfig cfg, Listener l) throws Exception {
    runOneClick(cfg, l, () -> false);
  }

  public interface CancellationToken {
    boolean isCancelled();
  }

  public static void runOneClick(OneClickConfig cfg, Listener l, CancellationToken token) throws Exception {
    Path gameDir = cfg.gameDir().toAbsolutePath().normalize();
    if (!Files.isDirectory(gameDir)) throw new IOException("Game folder not found: " + gameDir);

    Path backupDir = defaultBackupDir(gameDir);
    Files.createDirectories(backupDir);
    Path cachePath = backupDir.resolve("translation_cache.json");
    var tr = new Translator(cachePath);
    var om = new ObjectMapper();

    l.onStatus("Scanning files...");
    var candidates = Scanner.scanGameFolder(gameDir, cfg.focusOnly(), 8);
    if (candidates.isEmpty()) {
      l.onDone("No candidate text files found.");
      return;
    }
    l.onStatus("Found " + candidates.size() + " candidate files.");

    int total = candidates.size();
    int modified = 0;

    for (int i = 0; i < total; i++) {
      if (token != null && token.isCancelled()) {
        l.onDone("Cancelled. Backup: " + backupDir);
        tr.saveCache();
        return;
      }
      var p = candidates.get(i);
      l.onProgress(i + 1, total, p.getFileName().toString());
      l.onCurrentFile(p.toString());

      boolean changed;
      try {
        changed = processFile(p, gameDir, backupDir, tr, om, cfg, l);
      } catch (Exception e) {
        l.onLog("[WARN] Failed: " + p + " (" + e.getMessage() + ")");
        continue;
      }
      if (changed) modified++;
    }

    tr.saveCache();

    if (cfg.injectFont()) {
      l.onStatus("Font step (best-effort)...");
      try {
        FontInjector.tryInjectFont(gameDir, backupDir, cfg.fontName(), l);
      } catch (Exception e) {
        l.onLog("[WARN] Font injection skipped: " + e.getMessage());
      }
    }

    l.onDone("Done. Modified " + modified + " files. Backup: " + backupDir);
  }

  private static Path defaultBackupDir(Path gameDir) {
    var ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
    var parent = gameDir.getParent() == null ? gameDir : gameDir.getParent();
    return parent.resolve("_orrab_backup_" + ts);
  }

  private static boolean processFile(
      Path file,
      Path gameDir,
      Path backupDir,
      Translator tr,
      ObjectMapper om,
      OneClickConfig cfg,
      Listener l
  ) throws Exception {
    String ext = Safety.extOf(file.getFileName().toString().toLowerCase());
    var tf = readTextBestEffort(file);
    String src = tf.text();

    Optional<String> maybe = switch (ext) {
      case ".json" -> processJson(file, src, tr, om, cfg);
      case ".csv" -> processCsv(file, src, tr, cfg, ',');
      case ".tsv" -> processCsv(file, src, tr, cfg, '\t');
      case ".ini", ".cfg" -> processIni(file, src, tr, cfg);
      case ".xml" -> processXml(file, src, tr, cfg);
      case ".txt", ".yaml", ".yml" -> processLinesIfFocus(file, src, tr, cfg);
      default -> Optional.empty();
    };

    if (maybe.isEmpty()) return false;
    String newText = maybe.get();
    if (newText.equals(src)) return false;

    backupOriginal(file, gameDir, backupDir);
    Files.writeString(file, newText, tf.charset());
    return true;
  }

  private static void backupOriginal(Path file, Path gameDir, Path backupDir) throws IOException {
    Path rel = gameDir.relativize(file.toAbsolutePath().normalize());
    Path dst = backupDir.resolve("originals").resolve(rel);
    Files.createDirectories(dst.getParent());
    if (!Files.exists(dst)) Files.copy(file, dst, StandardCopyOption.COPY_ATTRIBUTES);
  }

  private static boolean isTargetString(String key, Path path, String value) {
    if (!Safety.fileIsFocus(path)) {
      if (!(Safety.isMenuOrSettingsLike(key, path) || Safety.isDialogueLike(key, path))) return false;
    }
    return true;
  }

  private static Optional<String> processJson(Path file, String src, Translator tr, ObjectMapper om, OneClickConfig cfg) throws Exception {
    JsonNode root = om.readTree(src);
    var updates = new HashMap<String, String>();

    walkJsonStrings(root, "", (k, v) -> {
      if (!isTargetString(k, file, v)) return;
      if (!Safety.shouldTranslateText(v)) return;
      try {
        String out = tr.translateToArabic(v);
        out = Safety.keepPlaceholders(v, out);
        out = ArabicFix.shapeArabic(out, cfg.fixArabic());
        if (!Objects.equals(out, v)) updates.put(k, out);
      } catch (Exception ignored) {
      }
    });

    if (updates.isEmpty()) return Optional.empty();
    for (var e : updates.entrySet()) setJsonString(om, root, e.getKey(), e.getValue());
    String newText = om.writerWithDefaultPrettyPrinter().writeValueAsString(root);
    if (newText.equals(src)) return Optional.empty();
    return Optional.of(newText);
  }

  private static void walkJsonStrings(JsonNode node, String prefix, BiConsumer<String, String> cb) {
    if (node == null) return;
    if (node.isObject()) {
      node.fields().forEachRemaining(e -> {
        String kp = prefix.isEmpty() ? e.getKey() : prefix + "." + e.getKey();
        walkJsonStrings(e.getValue(), kp, cb);
      });
    } else if (node.isArray()) {
      int i = 0;
      for (JsonNode child : node) {
        walkJsonStrings(child, prefix + "[" + i + "]", cb);
        i++;
      }
    } else if (node.isTextual()) {
      cb.accept(prefix, node.asText());
    }
  }

  private static boolean setJsonString(ObjectMapper om, JsonNode root, String keyPath, String newValue) {
    if (keyPath == null || keyPath.isEmpty()) return false;
    JsonNode cur = root;
    var parts = keyPath.split("\\.(?![^\\[]*\\])");
    for (int i = 0; i < parts.length; i++) {
      var part = parts[i];
      var m = java.util.regex.Pattern.compile("([^\\[]+)(\\[(\\d+)\\])?").matcher(part);
      if (!m.matches()) return false;
      String name = m.group(1);
      String idx = m.group(3);

      if (cur == null || !cur.isObject()) return false;
      var obj = (ObjectNode) cur;
      var next = obj.get(name);
      if (next == null) return false;

      if (idx == null) {
        if (i == parts.length - 1) {
          if (next.isTextual()) {
            obj.put(name, newValue);
            return true;
          }
          return false;
        }
        cur = next;
      } else {
        if (!next.isArray()) return false;
        int j = Integer.parseInt(idx);
        var arr = (ArrayNode) next;
        if (j < 0 || j >= arr.size()) return false;
        if (i == parts.length - 1) {
          if (arr.get(j).isTextual()) {
            arr.set(j, om.getNodeFactory().textNode(newValue));
            return true;
          }
          return false;
        }
        cur = arr.get(j);
      }
    }
    return false;
  }

  private static Optional<String> processCsv(Path file, String src, Translator tr, OneClickConfig cfg, char delimiter) throws Exception {
    var reader = new StringReader(src);
    var format = CSVFormat.DEFAULT.builder().setDelimiter(delimiter).build();
    var parser = CSVParser.parse(reader, format);
    var records = parser.getRecords();

    boolean changed = false;
    var outRows = new ArrayList<List<String>>();

    int r = 0;
    for (CSVRecord rec : records) {
      var row = new ArrayList<String>();
      int c = 0;
      for (String cell : rec) {
        String key = "r" + r + "c" + c;
        String v = cell;
        if (isTargetString(key, file, v) && Safety.shouldTranslateText(v)) {
          try {
            String t = tr.translateToArabic(v);
            t = Safety.keepPlaceholders(v, t);
            t = ArabicFix.shapeArabic(t, cfg.fixArabic());
            if (!Objects.equals(t, v)) {
              v = t;
              changed = true;
            }
          } catch (Exception ignored) {
          }
        }
        row.add(v);
        c++;
      }
      outRows.add(row);
      r++;
    }

    if (!changed) return Optional.empty();

    var sw = new StringWriter();
    try (var printer = new CSVPrinter(sw, format)) {
      for (var row : outRows) printer.printRecord(row);
    }
    return Optional.of(sw.toString());
  }

  private static Optional<String> processIni(Path file, String src, Translator tr, OneClickConfig cfg) throws Exception {
    var lines = src.split("\\R", -1);
    boolean changed = false;
    var out = new StringBuilder();

    for (int i = 0; i < lines.length; i++) {
      String line = lines[i];
      String trimmed = line.trim();
      if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith(";") || trimmed.startsWith("[")) {
        out.append(line);
      } else if (trimmed.contains("=")) {
        int eq = line.indexOf('=');
        String left = line.substring(0, eq);
        String right = line.substring(eq + 1).trim();
        String key = left.trim();
        String newRight = right;
        if (isTargetString(key, file, right) && Safety.shouldTranslateText(right)) {
          try {
            String t = tr.translateToArabic(right);
            t = Safety.keepPlaceholders(right, t);
            t = ArabicFix.shapeArabic(t, cfg.fixArabic());
            if (!Objects.equals(t, right)) {
              newRight = t;
              changed = true;
            }
          } catch (Exception ignored) {
          }
        }
        out.append(left).append("=").append(newRight);
      } else {
        out.append(line);
      }
      if (i < lines.length - 1) out.append("\n");
    }

    if (!changed) return Optional.empty();
    return Optional.of(out.toString());
  }

  private static Optional<String> processXml(Path file, String src, Translator tr, OneClickConfig cfg) throws Exception {
    var dbf = DocumentBuilderFactory.newInstance();
    dbf.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
    var db = dbf.newDocumentBuilder();
    Document doc = db.parse(new org.xml.sax.InputSource(new StringReader(src)));

    boolean[] changed = {false};
    walkXml(doc.getDocumentElement(), (key, val, node, attrName) -> {
      if (!isTargetString(key, file, val)) return;
      if (!Safety.shouldTranslateText(val)) return;
      try {
        String t = tr.translateToArabic(val);
        t = Safety.keepPlaceholders(val, t);
        t = ArabicFix.shapeArabic(t, cfg.fixArabic());
        if (!Objects.equals(t, val)) {
          if (attrName != null) ((Element) node).setAttribute(attrName, t);
          else node.setTextContent(t);
          changed[0] = true;
        }
      } catch (Exception ignored) {
      }
    });

    if (!changed[0]) return Optional.empty();

    var tf = TransformerFactory.newInstance().newTransformer();
    tf.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "no");
    tf.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
    tf.setOutputProperty(OutputKeys.INDENT, "yes");
    var sw = new StringWriter();
    tf.transform(new DOMSource(doc), new StreamResult(sw));
    return Optional.of(sw.toString());
  }

  private interface XmlStringConsumer {
    void accept(String key, String value, Node node, String attrName);
  }

  private static void walkXml(Element root, XmlStringConsumer cb) {
    if (root == null) return;

    // attributes
    var attrs = root.getAttributes();
    for (int i = 0; i < attrs.getLength(); i++) {
      var a = attrs.item(i);
      cb.accept(pathOf(root) + "@" + a.getNodeName(), a.getNodeValue(), root, a.getNodeName());
    }

    // text node (only if not whitespace)
    var text = root.getTextContent();
    if (text != null && !text.trim().isEmpty() && root.getChildNodes().getLength() == 1) {
      cb.accept(pathOf(root) + "#text", text, root, null);
    }

    NodeList children = root.getChildNodes();
    for (int i = 0; i < children.getLength(); i++) {
      Node n = children.item(i);
      if (n instanceof Element e) walkXml(e, cb);
    }
  }

  private static String pathOf(Node n) {
    var parts = new ArrayList<String>();
    Node cur = n;
    while (cur != null && cur.getNodeType() == Node.ELEMENT_NODE) {
      parts.add(cur.getNodeName());
      cur = cur.getParentNode();
    }
    Collections.reverse(parts);
    return "/" + String.join("/", parts);
  }

  private static Optional<String> processLinesIfFocus(Path file, String src, Translator tr, OneClickConfig cfg) throws Exception {
    if (!Safety.fileIsFocus(file)) return Optional.empty();
    var lines = src.split("\\R", -1);
    boolean changed = false;
    var out = new StringBuilder();

    for (int i = 0; i < lines.length; i++) {
      String line = lines[i];
      String trimmed = line.trim();
      if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith(";") || trimmed.startsWith("//")) {
        out.append(line);
      } else if (Safety.shouldTranslateText(trimmed)) {
        try {
          String t = tr.translateToArabic(trimmed);
          t = Safety.keepPlaceholders(trimmed, t);
          t = ArabicFix.shapeArabic(t, cfg.fixArabic());
          if (!Objects.equals(t, trimmed)) {
            int prefixLen = line.length() - line.stripLeading().length();
            out.append(line.substring(0, prefixLen)).append(t);
            changed = true;
          } else out.append(line);
        } catch (Exception e) {
          out.append(line);
        }
      } else out.append(line);
      if (i < lines.length - 1) out.append("\n");
    }

    if (!changed) return Optional.empty();
    return Optional.of(out.toString());
  }

  private static TextFile readTextBestEffort(Path file) throws IOException {
    byte[] raw = Files.readAllBytes(file);
    Charset cs = detectCharset(raw);
    String text = new String(raw, cs);
    return new TextFile(text, cs);
  }

  private record TextFile(String text, Charset charset) {}

  private static Charset detectCharset(byte[] raw) {
    if (raw.length >= 3 && (raw[0] & 0xFF) == 0xEF && (raw[1] & 0xFF) == 0xBB && (raw[2] & 0xFF) == 0xBF)
      return StandardCharsets.UTF_8;
    if (raw.length >= 2 && (raw[0] & 0xFF) == 0xFF && (raw[1] & 0xFF) == 0xFE)
      return StandardCharsets.UTF_16LE;
    if (raw.length >= 2 && (raw[0] & 0xFF) == 0xFE && (raw[1] & 0xFF) == 0xFF)
      return StandardCharsets.UTF_16BE;
    // Try UTF-8 strict-ish
    try {
      var s = new String(raw, StandardCharsets.UTF_8);
      var back = s.getBytes(StandardCharsets.UTF_8);
      // heuristic: if roundtrip keeps most bytes
      if (Math.abs(back.length - raw.length) <= 2) return StandardCharsets.UTF_8;
    } catch (Exception ignored) {
    }
    // common fallback in games
    try {
      return Charset.forName("windows-1252");
    } catch (Exception ignored) {
      return StandardCharsets.UTF_8;
    }
  }

  @FunctionalInterface
  private interface BiConsumer<A, B> {
    void accept(A a, B b);
  }
}

