package com.example.ttlogisticsdatabasedesignsystem;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.stage.Stage;

public class TTLogisticsApp extends Application {

    // Window configuration
    private static final double WINDOW_WIDTH = 900;
    private static final double WINDOW_HEIGHT = 600;
    private static final double MIN_WIDTH = 800;
    private static final double MIN_HEIGHT = 550;
    private static final String CSS_PATH = "/com/example/ttlogisticsdatabasedesignsystem/login.css";
    private static final String LOGIN_FXML = "/com/example/ttlogisticsdatabasedesignsystem/login.fxml";

    @Override
    public void start(Stage primaryStage) {
        try {
            // Load login screen
            FXMLLoader loader = new FXMLLoader(getClass().getResource(LOGIN_FXML));
            Parent root = loader.load();

            // Create scene with CSS
            Scene scene = createSceneWithCSS(root);

            // Configure and show stage
            primaryStage.setTitle("TT Logistics - Login");
            primaryStage.setScene(scene);
            primaryStage.setMinWidth(MIN_WIDTH);
            primaryStage.setMinHeight(MIN_HEIGHT);
            primaryStage.centerOnScreen();
            primaryStage.show();

        } catch (Exception e) {
            showError("Failed to start application: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // 🔥 Create scene with CSS applied (reuse in controllers)
    public static Scene createSceneWithCSS(Parent root) {
        return createSceneWithCSS(root, WINDOW_WIDTH, WINDOW_HEIGHT);
    }

    public static Scene createSceneWithCSS(Parent root, double width, double height) {
        Scene scene = new Scene(root, width, height);
        String cssUrl = TTLogisticsApp.class.getResource(CSS_PATH).toExternalForm();
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl);
        }
        return scene;
    }

    // Show error alert to user
    private void showError(String message) {
        Alert alert = new Alert(AlertType.ERROR);
        alert.setTitle("Application Error");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public static void main(String[] args) {
        launch(args);
    }
}