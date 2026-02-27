package com.orrab.localization.ui;

import com.orrab.localization.core.Pipeline;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.stage.DirectoryChooser;

import java.io.FileInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

public final class MainView {
  private final BorderPane root = new BorderPane();

  private final TextField gameDirField = new TextField();
  private final CheckBox focusOnly = new CheckBox("Focus only on localization/UI paths (safer, may miss texts)");
  private final CheckBox fixArabic = new CheckBox("Auto-Fix Arabic (ICU shaping + bidi)");
  private final CheckBox injectFont = new CheckBox("Try Font Injection (best-effort, with backup)");
  private final ComboBox<String> fontCombo = new ComboBox<>();
  private final Label fontPreview = new Label("مرحباً بالعالم");

  private final Label status = new Label("Idle.");
  private final Label currentFile = new Label("(no file)");
  private final ProgressBar progress = new ProgressBar(0);
  private final Label progressText = new Label("0 / 0");
  private final TextArea logs = new TextArea();

  private final Button startBtn = new Button("Start (One‑Click)");
  private final Button stopBtn = new Button("Stop");

  private final AtomicBoolean cancel = new AtomicBoolean(false);
  private Task<Void> running;

  public MainView() {
    build();
  }

  public Parent root() {
    return root;
  }

  private void build() {
    root.setPadding(new Insets(18));
    var glass = new VBox(10);
    glass.getStyleClass().add("glass-card");
    glass.setPadding(new Insets(18));
    root.setCenter(glass);

    var header = new VBox(4);
    var title = new Label("عُرّاب التعريب — Orrab Localization");
    title.getStyleClass().add("title");
    var sub = new Label("One‑Click تعريب (Menus/Settings/Dialogues) — مع حماية System/Internal وملفات الكود");
    sub.getStyleClass().add("subtitle");
    header.getChildren().addAll(title, sub);

    var content = new GridPane();
    content.setHgap(20);
    content.setVgap(12);
    ColumnConstraints c1 = new ColumnConstraints();
    c1.setPercentWidth(50);
    ColumnConstraints c2 = new ColumnConstraints();
    c2.setPercentWidth(50);
    content.getColumnConstraints().addAll(c1, c2);

    var left = buildLeft();
    var right = buildRight();
    var bottom = buildBottom();

    content.add(left, 0, 0);
    content.add(right, 1, 0);
    content.add(bottom, 0, 1, 2, 1);
    GridPane.setVgrow(bottom, Priority.ALWAYS);

    glass.getChildren().addAll(header, content);

    fixArabic.setSelected(true);
    injectFont.setSelected(false);
    focusOnly.setSelected(false);

    stopBtn.setDisable(true);
    progress.setPrefWidth(420);
    logs.setEditable(false);
    logs.setWrapText(true);

    fontCombo.getItems().addAll("Cairo", "Tajawal", "Almarai");
    fontCombo.getSelectionModel().select("Cairo");
    fontCombo.valueProperty().addListener((_o, _a, _b) -> updateFontPreview());
    updateFontPreview();

    attachButtonEffects();
    hookActions();
    log("Ready.");
  }

  private void attachButtonEffects() {
    startBtn.getStyleClass().addAll("btn", "btn-start");
    stopBtn.getStyleClass().addAll("btn", "btn-stop");

    FxAnim.attachHoverAndPulse(
        startBtn,
        Color.web("#1f3a2b"),
        Color.web("#255a3d"),
        Color.web("#2f7a52"),
        javafx.util.Duration.millis(160)
    );
    FxAnim.attachHoverAndPulse(
        stopBtn,
        Color.web("#3a1f1f"),
        Color.web("#5a2525"),
        Color.web("#7a2f2f"),
        javafx.util.Duration.millis(160)
    );
  }

  private Pane buildLeft() {
    var card = new VBox(10);
    card.getStyleClass().add("card");
    card.setPadding(new Insets(14));

    var h1 = new Label("Game Folder");
    h1.setStyle("-fx-text-fill:#e9eefc; -fx-font-size:16px; -fx-font-weight:700;");

    var row = new HBox(10);
    row.setAlignment(Pos.CENTER_LEFT);
    HBox.setHgrow(gameDirField, Priority.ALWAYS);
    gameDirField.setPromptText("Select the Unity game folder...");
    gameDirField.setPrefHeight(36);
    var browse = new Button("Browse");
    browse.getStyleClass().add("btn");
    FxAnim.attachHoverAndPulse(browse, Color.web("#1b2230"), Color.web("#243044"),
        Color.web("#344663"), javafx.util.Duration.millis(140));
    browse.setOnAction(_e -> pickFolder());
    row.getChildren().addAll(gameDirField, browse);

    var h2 = new Label("Options");
    h2.setStyle("-fx-text-fill:#e9eefc; -fx-font-size:16px; -fx-font-weight:700;");

    var h3 = new Label("Font Preview");
    h3.setStyle("-fx-text-fill:#e9eefc; -fx-font-size:16px; -fx-font-weight:700;");

    var actions = new HBox(10, startBtn, stopBtn);
    actions.setAlignment(Pos.CENTER);
    HBox.setHgrow(startBtn, Priority.ALWAYS);
    HBox.setHgrow(stopBtn, Priority.ALWAYS);
    startBtn.setMaxWidth(Double.MAX_VALUE);
    stopBtn.setMaxWidth(Double.MAX_VALUE);

    card.getChildren().addAll(h1, row, h2, focusOnly, fixArabic, injectFont, h3, fontCombo, fontPreview, actions);
    return card;
  }

  private Pane buildRight() {
    var card = new VBox(10);
    card.getStyleClass().add("card");
    card.setPadding(new Insets(14));

    var h = new Label("Progress Center");
    h.setStyle("-fx-text-fill:#e9eefc; -fx-font-size:16px; -fx-font-weight:700;");

    status.getStyleClass().add("subtitle");
    currentFile.setStyle("-fx-text-fill:#e9eefc;");
    currentFile.setWrapText(true);

    progress.getStyleClass().add("progress-bar");
    progressText.getStyleClass().add("subtitle");

    var hint = new Label("Tip: ضع نصوص التعريب غالباً في StreamingAssets / localization.\nسيتم إنشاء نسخة احتياطية للملفات المعدلة.");
    hint.getStyleClass().add("label-muted");

    card.getChildren().addAll(h, status, currentFile, progress, progressText, hint);
    return card;
  }

  private Pane buildBottom() {
    var card = new VBox(10);
    card.getStyleClass().add("card");
    card.setPadding(new Insets(14));
    VBox.setVgrow(logs, Priority.ALWAYS);

    var h = new Label("Live Logs");
    h.setStyle("-fx-text-fill:#e9eefc; -fx-font-size:16px; -fx-font-weight:700;");

    logs.setPrefRowCount(8);
    card.getChildren().addAll(h, logs);
    return card;
  }

  private void hookActions() {
    startBtn.setOnAction(_e -> start());
    stopBtn.setOnAction(_e -> {
      cancel.set(true);
      log("Stop requested (best-effort).");
      if (running != null) running.cancel();
    });
  }

  private void pickFolder() {
    var dc = new DirectoryChooser();
    dc.setTitle("Select Unity Game Folder");
    var f = dc.showDialog(root.getScene().getWindow());
    if (f != null) gameDirField.setText(f.getAbsolutePath());
  }

  private void setBusy(boolean busy) {
    startBtn.setDisable(busy);
    stopBtn.setDisable(!busy);
  }

  private void start() {
    if (running != null && running.isRunning()) return;
    cancel.set(false);

    String dir = gameDirField.getText().trim().replace("\"", "");
    if (dir.isBlank() || !Files.isDirectory(Path.of(dir))) {
      log("Please choose a valid game folder.");
      return;
    }

    setBusy(true);
    progress.setProgress(0);
    status.setText("Starting...");
    currentFile.setText("(preparing)");
    progressText.setText("0 / 0");

    var cfg = new Pipeline.OneClickConfig(
        Path.of(dir),
        focusOnly.isSelected(),
        fixArabic.isSelected(),
        injectFont.isSelected(),
        fontCombo.getValue()
    );

    running = new Task<>() {
      @Override
      protected Void call() throws Exception {
        Pipeline.runOneClick(cfg, new Pipeline.Listener() {
          @Override public void onStatus(String msg) { Platform.runLater(() -> { status.setText(msg); log(msg); }); }
          @Override public void onLog(String msg) { Platform.runLater(() -> log(msg)); }
          @Override public void onCurrentFile(String path) { Platform.runLater(() -> currentFile.setText(path)); }
          @Override public void onProgress(int current, int total, String fileName) {
            updateProgress(current, total);
            Platform.runLater(() -> {
              progressText.setText(current + " / " + total);
              status.setText("Working: " + fileName);
            });
          }
          @Override public void onDone(String msg) { Platform.runLater(() -> { log(msg); status.setText("Done."); }); }
        }, cancel::get);
        return null;
      }
    };

    progress.progressProperty().bind(running.progressProperty());
    running.setOnSucceeded(_e -> finish());
    running.setOnFailed(_e -> {
      var ex = running.getException();
      log("[ERROR] " + (ex == null ? "Unknown error" : ex.getMessage()));
      finish();
    });
    running.setOnCancelled(_e -> finish());

    var th = new Thread(running, "orrab-worker");
    th.setDaemon(true);
    th.start();
  }

  private void finish() {
    progress.progressProperty().unbind();
    setBusy(false);
  }

  private void updateFontPreview() {
    var name = fontCombo.getValue();
    fontPreview.setText("مرحباً بالعالم");
    fontPreview.setStyle("-fx-text-fill:#e9eefc; -fx-font-size:22px; -fx-font-weight:700;");

    try {
      var root = Path.of(System.getProperty("user.dir")).resolve("assets").resolve("fonts");
      if (Files.isDirectory(root)) {
        var wanted = name.toLowerCase(Locale.ROOT).replace(" ", "");
        try (var s = Files.list(root)) {
          var hit = s.filter(p -> {
            var n = p.getFileName().toString().toLowerCase(Locale.ROOT).replace(" ", "");
            return (n.endsWith(".ttf") || n.endsWith(".otf")) && n.contains(wanted);
          }).findFirst().orElse(null);
          if (hit != null) {
            try (var fis = new FileInputStream(hit.toFile())) {
              var f = Font.loadFont(fis, 22);
              if (f != null) {
                fontPreview.setFont(f);
                return;
              }
            }
          }
        }
      }
    } catch (Exception ignored) {
    }

    try {
      fontPreview.setFont(Font.font(name, 22));
    } catch (Exception ignored) {
    }
  }

  private void log(String msg) {
    var ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    logs.appendText("[" + ts + "] " + msg + "\n");
  }
}

package com.orrab.localization.ui;

import com.orrab.localization.core.Pipeline;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.stage.DirectoryChooser;

import java.io.FileInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

public final class MainView {
  private final BorderPane root = new BorderPane();

  private final TextField gameDirField = new TextField();
  private final CheckBox focusOnly = new CheckBox("Focus only on localization/UI paths (safer, may miss texts)");
  private final CheckBox fixArabic = new CheckBox("Auto-Fix Arabic (ICU shaping + bidi)");
  private final CheckBox injectFont = new CheckBox("Try Font Injection (best-effort, with backup)");
  private final ComboBox<String> fontCombo = new ComboBox<>();
  private final Label fontPreview = new Label("مرحباً بالعالم");

  private final Label status = new Label("Idle.");
  private final Label currentFile = new Label("(no file)");
  private final ProgressBar progress = new ProgressBar(0);
  private final Label progressText = new Label("0 / 0");
  private final TextArea logs = new TextArea();

  private final Button startBtn = new Button("Start (One‑Click)");
  private final Button stopBtn = new Button("Stop");

  private final AtomicBoolean cancel = new AtomicBoolean(false);
  private Task<Void> running;

  public MainView() {
    build();
  }

  public Parent root() {
    return root;
  }

  private void build() {
    root.setPadding(new Insets(18));
    var glass = new VBox(10);
    glass.getStyleClass().add("glass-card");
    glass.setPadding(new Insets(18));
    root.setCenter(glass);

    var header = new VBox(4);
    var title = new Label("عُرّاب التعريب — Orrab Localization");
    title.getStyleClass().add("title");
    var sub = new Label("One‑Click تعريب (Menus/Settings/Dialogues) — مع حماية System/Internal وملفات الكود");
    sub.getStyleClass().add("subtitle");
    header.getChildren().addAll(title, sub);

    var content = new GridPane();
    content.setHgap(20);
    content.setVgap(12);
    ColumnConstraints c1 = new ColumnConstraints();
    c1.setPercentWidth(50);
    ColumnConstraints c2 = new ColumnConstraints();
    c2.setPercentWidth(50);
    content.getColumnConstraints().addAll(c1, c2);

    var left = buildLeft();
    var right = buildRight();
    var bottom = buildBottom();

    content.add(left, 0, 0);
    content.add(right, 1, 0);
    content.add(bottom, 0, 1, 2, 1);
    GridPane.setVgrow(bottom, Priority.ALWAYS);

    glass.getChildren().addAll(header, content);

    fixArabic.setSelected(true);
    injectFont.setSelected(false);
    focusOnly.setSelected(false);

    stopBtn.setDisable(true);
    progress.setPrefWidth(420);
    logs.setEditable(false);
    logs.setWrapText(true);

    fontCombo.getItems().addAll("Cairo", "Tajawal", "Almarai");
    fontCombo.getSelectionModel().select("Cairo");
    fontCombo.valueProperty().addListener((_o, _a, _b) -> updateFontPreview());
    updateFontPreview();

    attachButtonEffects();
    hookActions();
    log("Ready.");
  }

  private void attachButtonEffects() {
    startBtn.getStyleClass().addAll("btn", "btn-start");
    stopBtn.getStyleClass().addAll("btn", "btn-stop");

    FxAnim.attachHoverAndPulse(
        startBtn,
        Color.web("#1f3a2b"),
        Color.web("#255a3d"),
        Color.web("#2f7a52"),
        javafx.util.Duration.millis(160)
    );
    FxAnim.attachHoverAndPulse(
        stopBtn,
        Color.web("#3a1f1f"),
        Color.web("#5a2525"),
        Color.web("#7a2f2f"),
        javafx.util.Duration.millis(160)
    );
  }

  private Pane buildLeft() {
    var card = new VBox(10);
    card.getStyleClass().add("card");
    card.setPadding(new Insets(14));

    var h1 = new Label("Game Folder");
    h1.setStyle("-fx-text-fill:#e9eefc; -fx-font-size:16px; -fx-font-weight:700;");

    var row = new HBox(10);
    row.setAlignment(Pos.CENTER_LEFT);
    HBox.setHgrow(gameDirField, Priority.ALWAYS);
    gameDirField.setPromptText("Select the Unity game folder...");
    gameDirField.setPrefHeight(36);
    var browse = new Button("Browse");
    browse.getStyleClass().add("btn");
    FxAnim.attachHoverAndPulse(browse, Color.web("#1b2230"), Color.web("#243044"), Color.web("#344663"), javafx.util.Duration.millis(140));
    browse.setOnAction(_e -> pickFolder());
    row.getChildren().addAll(gameDirField, browse);

    var h2 = new Label("Options");
    h2.setStyle("-fx-text-fill:#e9eefc; -fx-font-size:16px; -fx-font-weight:700;");

    var h3 = new Label("Font Preview");
    h3.setStyle("-fx-text-fill:#e9eefc; -fx-font-size:16px; -fx-font-weight:700;");

    var actions = new HBox(10, startBtn, stopBtn);
    actions.setAlignment(Pos.CENTER);
    HBox.setHgrow(startBtn, Priority.ALWAYS);
    HBox.setHgrow(stopBtn, Priority.ALWAYS);
    startBtn.setMaxWidth(Double.MAX_VALUE);
    stopBtn.setMaxWidth(Double.MAX_VALUE);

    card.getChildren().addAll(h1, row, h2, focusOnly, fixArabic, injectFont, h3, fontCombo, fontPreview, actions);
    return card;
  }

  private Pane buildRight() {
    var card = new VBox(10);
    card.getStyleClass().add("card");
    card.setPadding(new Insets(14));

    var h = new Label("Progress Center");
    h.setStyle("-fx-text-fill:#e9eefc; -fx-font-size:16px; -fx-font-weight:700;");

    status.getStyleClass().add("subtitle");
    currentFile.setStyle("-fx-text-fill:#e9eefc;");
    currentFile.setWrapText(true);

    progress.getStyleClass().add("progress-bar");
    progressText.getStyleClass().add("subtitle");

    var hint = new Label("Tip: ضع نصوص التعريب غالباً في StreamingAssets / localization.\nسيتم إنشاء نسخة احتياطية للملفات المعدلة.");
    hint.getStyleClass().add("label-muted");

    card.getChildren().addAll(h, status, currentFile, progress, progressText, hint);
    return card;
  }

  private Pane buildBottom() {
    var card = new VBox(10);
    card.getStyleClass().add("card");
    card.setPadding(new Insets(14));
    VBox.setVgrow(logs, Priority.ALWAYS);

    var h = new Label("Live Logs");
    h.setStyle("-fx-text-fill:#e9eefc; -fx-font-size:16px; -fx-font-weight:700;");

    logs.setPrefRowCount(8);
    card.getChildren().addAll(h, logs);
    return card;
  }

  private void hookActions() {
    startBtn.setOnAction(_e -> start());
    stopBtn.setOnAction(_e -> {
      cancel.set(true);
      log("Stop requested (best-effort).");
      if (running != null) running.cancel();
    });
  }

  private void pickFolder() {
    var dc = new DirectoryChooser();
    dc.setTitle("Select Unity Game Folder");
    var f = dc.showDialog(root.getScene().getWindow());
    if (f != null) gameDirField.setText(f.getAbsolutePath());
  }

  private void setBusy(boolean busy) {
    startBtn.setDisable(busy);
    stopBtn.setDisable(!busy);
  }

  private void start() {
    if (running != null && running.isRunning()) return;
    cancel.set(false);

    String dir = gameDirField.getText().trim().replace("\"", "");
    if (dir.isBlank() || !Files.isDirectory(Path.of(dir))) {
      log("Please choose a valid game folder.");
      return;
    }

    setBusy(true);
    progress.setProgress(0);
    status.setText("Starting...");
    currentFile.setText("(preparing)");
    progressText.setText("0 / 0");

    var cfg = new Pipeline.OneClickConfig(
        Path.of(dir),
        focusOnly.isSelected(),
        fixArabic.isSelected(),
        injectFont.isSelected(),
        fontCombo.getValue()
    );

    running = new Task<>() {
      @Override
      protected Void call() throws Exception {
        Pipeline.runOneClick(cfg, new Pipeline.Listener() {
          @Override public void onStatus(String msg) { Platform.runLater(() -> { status.setText(msg); log(msg); }); }
          @Override public void onLog(String msg) { Platform.runLater(() -> log(msg)); }
          @Override public void onCurrentFile(String path) { Platform.runLater(() -> currentFile.setText(path)); }
          @Override public void onProgress(int current, int total, String fileName) {
            updateProgress(current, total);
            Platform.runLater(() -> {
              progressText.setText(current + " / " + total);
              status.setText("Working: " + fileName);
            });
          }
          @Override public void onDone(String msg) { Platform.runLater(() -> { log(msg); status.setText("Done."); }); }
        }, cancel::get);
        return null;
      }
    };

    progress.progressProperty().bind(running.progressProperty());
    running.setOnSucceeded(_e -> finish());
    running.setOnFailed(_e -> {
      var ex = running.getException();
      log("[ERROR] " + (ex == null ? "Unknown error" : ex.getMessage()));
      finish();
    });
    running.setOnCancelled(_e -> finish());

    var th = new Thread(running, "orrab-worker");
    th.setDaemon(true);
    th.start();
  }

  private void finish() {
    progress.progressProperty().unbind();
    setBusy(false);
  }

  private void updateFontPreview() {
    var name = fontCombo.getValue();
    fontPreview.setText("مرحباً بالعالم");
    fontPreview.setStyle("-fx-text-fill:#e9eefc; -fx-font-size:22px; -fx-font-weight:700;");

    // Try load from assets/fonts first, else rely on installed fonts.
    try {
      var root = Path.of(System.getProperty("user.dir")).resolve("assets").resolve("fonts");
      if (Files.isDirectory(root)) {
        var wanted = name.toLowerCase(Locale.ROOT).replace(" ", "");
        try (var s = Files.list(root)) {
          var hit = s.filter(p -> {
            var n = p.getFileName().toString().toLowerCase(Locale.ROOT).replace(" ", "");
            return (n.endsWith(".ttf") || n.endsWith(".otf")) && n.contains(wanted);
          }).findFirst().orElse(null);
          if (hit != null) {
            try (var fis = new FileInputStream(hit.toFile())) {
              var f = Font.loadFont(fis, 22);
              if (f != null) {
                fontPreview.setFont(f);
                return;
              }
            }
          }
        }
      }
    } catch (Exception ignored) {
    }

    try {
      fontPreview.setFont(Font.font(name, 22));
    } catch (Exception ignored) {
    }
  }

  private void log(String msg) {
    var ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    logs.appendText("[" + ts + "] " + msg + "\n");
  }
}

