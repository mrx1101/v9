package com.orrab.localization.ui;

import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.control.Button;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.util.Duration;

public final class FxAnim {
  private FxAnim() {}

  public static void attachHoverAndPulse(Button btn, Color normal, Color hover, Color pressed, Duration hoverMs) {
    ObjectProperty<Color> bg = new SimpleObjectProperty<>(normal);
    bg.addListener((_o, _a, c) ->
        btn.setBackground(new Background(new BackgroundFill(c, new CornerRadii(12), null))));
    btn.setBackground(new Background(new BackgroundFill(normal, new CornerRadii(12), null)));

    var tlHolder = new SimpleObjectProperty<Timeline>();

    Runnable cancel = () -> {
      var tl = tlHolder.get();
      if (tl != null) tl.stop();
    };

    btn.setOnMouseEntered(_e -> {
      if (btn.isDisabled()) return;
      cancel.run();
      var tl = new Timeline(
          new KeyFrame(Duration.ZERO, new KeyValue(bg, bg.get())),
          new KeyFrame(hoverMs, new KeyValue(bg, hover))
      );
      tlHolder.set(tl);
      tl.play();
    });

    btn.setOnMouseExited(_e -> {
      if (btn.isDisabled()) return;
      cancel.run();
      var tl = new Timeline(
          new KeyFrame(Duration.ZERO, new KeyValue(bg, bg.get())),
          new KeyFrame(hoverMs, new KeyValue(bg, normal))
      );
      tlHolder.set(tl);
      tl.play();
    });

    btn.setOnMousePressed(_e -> {
      if (btn.isDisabled()) return;
      cancel.run();
      bg.set(pressed);
      pulse(btn);
    });

    btn.setOnMouseReleased(_e -> {
      if (btn.isDisabled()) return;
      bg.set(hover);
    });
  }

  public static void pulse(Button btn) {
    var st = new ScaleTransition(Duration.millis(120), btn);
    st.setFromX(1.0);
    st.setFromY(1.0);
    st.setToX(1.03);
    st.setToY(1.03);
    st.setAutoReverse(true);
    st.setCycleCount(2);
    st.play();
  }
}

package com.orrab.localization.ui;

import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.control.Button;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.util.Duration;

public final class FxAnim {
  private FxAnim() {}

  public static void attachHoverAndPulse(Button btn, Color normal, Color hover, Color pressed, Duration hoverMs) {
    ObjectProperty<Color> bg = new SimpleObjectProperty<>(normal);
    bg.addListener((_o, _a, c) -> btn.setBackground(new Background(new BackgroundFill(c, new CornerRadii(12), null))));
    btn.setBackground(new Background(new BackgroundFill(normal, new CornerRadii(12), null)));

    var tlHolder = new SimpleObjectProperty<Timeline>();

    Runnable cancel = () -> {
      var tl = tlHolder.get();
      if (tl != null) tl.stop();
    };

    btn.setOnMouseEntered(_e -> {
      if (btn.isDisabled()) return;
      cancel.run();
      var tl = new Timeline(
          new KeyFrame(Duration.ZERO, new KeyValue(bg, bg.get())),
          new KeyFrame(hoverMs, new KeyValue(bg, hover))
      );
      tlHolder.set(tl);
      tl.play();
    });

    btn.setOnMouseExited(_e -> {
      if (btn.isDisabled()) return;
      cancel.run();
      var tl = new Timeline(
          new KeyFrame(Duration.ZERO, new KeyValue(bg, bg.get())),
          new KeyFrame(hoverMs, new KeyValue(bg, normal))
      );
      tlHolder.set(tl);
      tl.play();
    });

    btn.setOnMousePressed(_e -> {
      if (btn.isDisabled()) return;
      cancel.run();
      bg.set(pressed);
      pulse(btn);
    });

    btn.setOnMouseReleased(_e -> {
      if (btn.isDisabled()) return;
      // return to hover if still inside; JavaFX will also fire entered/exited appropriately
      bg.set(hover);
    });
  }

  public static void pulse(Button btn) {
    var st = new ScaleTransition(Duration.millis(120), btn);
    st.setFromX(1.0);
    st.setFromY(1.0);
    st.setToX(1.03);
    st.setToY(1.03);
    st.setAutoReverse(true);
    st.setCycleCount(2);
    st.play();
  }
}

