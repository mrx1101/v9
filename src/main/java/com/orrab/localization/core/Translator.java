package com.orrab.localization.core;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public final class Translator {
  private final HttpClient http = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build();
  private final ObjectMapper om = new ObjectMapper();
  private final Map<String, String> cache = new HashMap<>();
  private final Path cachePath;

  public Translator(Path cachePath) {
    this.cachePath = cachePath;
    loadCache();
  }

  private void loadCache() {
    if (cachePath == null) return;
    try {
      if (!Files.exists(cachePath)) return;
      var node = om.readTree(Files.readString(cachePath, StandardCharsets.UTF_8));
      if (node != null && node.isObject()) {
        node.fields().forEachRemaining(e -> cache.put(e.getKey(), e.getValue().asText("")));
      }
    } catch (Exception ignored) {
    }
  }

  public void saveCache() {
    if (cachePath == null) return;
    try {
      Files.createDirectories(cachePath.getParent());
      var obj = om.createObjectNode();
      for (var e : cache.entrySet()) obj.put(e.getKey(), e.getValue());
      Files.writeString(cachePath, om.writerWithDefaultPrettyPrinter().writeValueAsString(obj), StandardCharsets.UTF_8);
    } catch (Exception ignored) {
    }
  }

  public String translateToArabic(String text) throws IOException, InterruptedException {
    if (text == null || text.isBlank()) return text;
    if (ArabicFix.containsArabic(text)) return text;
    if (cache.containsKey(text)) return cache.get(text);

    String q = URLEncoder.encode(text, StandardCharsets.UTF_8);
    var url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=ar&dt=t&q=" + q;

    var req = HttpRequest.newBuilder(URI.create(url))
        .GET()
        .header("User-Agent", "Mozilla/5.0")
        .build();

    var resp = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
      throw new IOException("Translation HTTP error: " + resp.statusCode());
    }

    String out = parseGoogleArray(resp.body());
    cache.put(text, out);
    return out;
  }

  private String parseGoogleArray(String body) throws IOException {
    JsonNode root = om.readTree(body);
    if (!root.isArray() || root.size() == 0) return body;
    var first = root.get(0);
    if (first == null || !first.isArray()) return body;

    var sb = new StringBuilder();
    for (JsonNode chunk : first) {
      if (chunk != null && chunk.isArray() && chunk.size() > 0) {
        var t = chunk.get(0);
        if (t != null && t.isTextual()) sb.append(t.asText());
      }
    }
    var s = sb.toString();
    return s.isBlank() ? body : s;
  }
}

package com.orrab.localization.core;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public final class Translator {
  private final HttpClient http = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build();
  private final ObjectMapper om = new ObjectMapper();
  private final Map<String, String> cache = new HashMap<>();
  private final Path cachePath;

  public Translator(Path cachePath) {
    this.cachePath = cachePath;
    loadCache();
  }

  private void loadCache() {
    if (cachePath == null) return;
    try {
      if (!Files.exists(cachePath)) return;
      var node = om.readTree(Files.readString(cachePath, StandardCharsets.UTF_8));
      if (node != null && node.isObject()) {
        node.fields().forEachRemaining(e -> cache.put(e.getKey(), e.getValue().asText("")));
      }
    } catch (Exception ignored) {
    }
  }

  public void saveCache() {
    if (cachePath == null) return;
    try {
      Files.createDirectories(cachePath.getParent());
      var obj = om.createObjectNode();
      for (var e : cache.entrySet()) obj.put(e.getKey(), e.getValue());
      Files.writeString(cachePath, om.writerWithDefaultPrettyPrinter().writeValueAsString(obj), StandardCharsets.UTF_8);
    } catch (Exception ignored) {
    }
  }

  public String translateToArabic(String text) throws IOException, InterruptedException {
    if (text == null || text.isBlank()) return text;
    if (ArabicFix.containsArabic(text)) return text;
    if (cache.containsKey(text)) return cache.get(text);

    // Free unofficial endpoint used by many clients (no API key).
    String q = URLEncoder.encode(text, StandardCharsets.UTF_8);
    var url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=ar&dt=t&q=" + q;

    var req = HttpRequest.newBuilder(URI.create(url))
        .GET()
        .header("User-Agent", "Mozilla/5.0")
        .build();

    var resp = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
      throw new IOException("Translation HTTP error: " + resp.statusCode());
    }

    String out = parseGoogleArray(resp.body());
    cache.put(text, out);
    return out;
  }

  private String parseGoogleArray(String body) throws IOException {
    // Response is a JSON array: [[["مرحبا","hello",...],...],...]
    JsonNode root = om.readTree(body);
    if (!root.isArray() || root.size() == 0) return body;
    var first = root.get(0);
    if (first == null || !first.isArray()) return body;

    var sb = new StringBuilder();
    for (JsonNode chunk : first) {
      if (chunk != null && chunk.isArray() && chunk.size() > 0) {
        var t = chunk.get(0);
        if (t != null && t.isTextual()) sb.append(t.asText());
      }
    }
    var s = sb.toString();
    return s.isBlank() ? body : s;
  }
}

