package com.orrab.localization;

import com.orrab.localization.ui.MainView;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class MainApp extends Application {
  @Override
  public void start(Stage stage) {
    var view = new MainView();
    var scene = new Scene(view.root(), 980, 640);
    scene.getStylesheets().add(MainApp.class.getResource("/styles/app.css").toExternalForm());
    stage.setTitle("عُرّاب التعريب - Orrab Localization (JavaFX)");
    stage.setMinWidth(900);
    stage.setMinHeight(600);
    stage.setScene(scene);
    stage.show();
  }

  public static void main(String[] args) {
    launch(args);
  }
}

package com.orrab.localization;

import com.orrab.localization.ui.MainView;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class MainApp extends Application {
  @Override
  public void start(Stage stage) {
    var view = new MainView();
    var scene = new Scene(view.root(), 980, 640);
    scene.getStylesheets().add(MainApp.class.getResource("/styles/app.css").toExternalForm());
    stage.setTitle("عُرّاب التعريب - Orrab Localization (JavaFX)");
    stage.setMinWidth(900);
    stage.setMinHeight(600);
    stage.setScene(scene);
    stage.show();
  }

  public static void main(String[] args) {
    launch(args);
  }
}

