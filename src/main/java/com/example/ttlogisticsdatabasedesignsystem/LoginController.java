package com.example.ttlogisticsdatabasedesignsystem;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class LoginController {

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private CheckBox rememberMeCheckBox;
    @FXML private Label errorMessageLabel;
    @FXML private Button loginButton;

    @FXML
    public void initialize() {
        usernameField.textProperty().addListener((obs, oldVal, newVal) ->
                errorMessageLabel.setVisible(false));
        passwordField.textProperty().addListener((obs, oldVal, newVal) ->
                errorMessageLabel.setVisible(false));
    }

    @FXML
    private void handleLogin() {
        String username = usernameField.getText().trim();
        String password = passwordField.getText();

        if (username.isEmpty() || password.isEmpty()) {
            showError("Enter username and password.");
            return;
        }

        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            if (conn == null) {
                showError("Cannot connect to database.");
                return;
            }

            // Check user credentials - search by username OR email
            String sql = "SELECT u.password, u.is_active, u.person_id FROM Users u WHERE u.username = ? OR u.email = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, username);
            stmt.setString(2, username);  // Allow login with email too
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                String storedPassword = rs.getString("password");
                boolean isActive = rs.getBoolean("is_active");
                int personId = rs.getInt("person_id");

                if (!isActive) {
                    showError("User account is deactivated.");
                    return;
                }

                // 🔥 Compare passwords (plain text as per your setup)
                if (password.equals(storedPassword)) {

                    // 🔥 Get user's full name from Person table
                    String getFullNameSQL = "SELECT full_name FROM Person WHERE person_id = ?";
                    PreparedStatement getNameStmt = conn.prepareStatement(getFullNameSQL);
                    getNameStmt.setInt(1, personId);
                    ResultSet nameRs = getNameStmt.executeQuery();

                    if (nameRs.next()) {
                        SessionManager.setCurrentUserFullName(nameRs.getString("full_name"));
                        System.out.println("✅ Login successful: " + nameRs.getString("full_name"));
                    }
                    nameRs.close();
                    getNameStmt.close();

                    // Update last login
                    try {
                        String updateLogin = "UPDATE Users SET last_login = CURRENT_TIMESTAMP WHERE person_id = ?";
                        PreparedStatement updateStmt = conn.prepareStatement(updateLogin);
                        updateStmt.setInt(1, personId);
                        updateStmt.executeUpdate();
                        updateStmt.close();
                    } catch (Exception e) {
                        // Optional: last_login update is not critical
                        System.out.println("⚠️ Could not update last_login: " + e.getMessage());
                    }

                    switchScene("/com/example/ttlogisticsdatabasedesignsystem/main_menu.fxml", "Main Menu");
                } else {
                    showError("Invalid username or password.");
                }
            } else {
                showError("User not found.");
            }
            rs.close();
            stmt.close();

        } catch (Exception e) {
            System.out.println("❌ Login error: " + e.getMessage());
            e.printStackTrace();
            showError("Login failed: " + e.getMessage());
        } finally {
            try { if (conn != null) conn.close(); } catch (Exception e) { e.printStackTrace(); }
        }
    }

    @FXML
    private void handleSignUp() {
        switchScene("/com/example/ttlogisticsdatabasedesignsystem/signup.fxml", "Sign Up");
    }

    private void showError(String message) {
        errorMessageLabel.setText(message);
        errorMessageLabel.setVisible(true);
    }

    private void switchScene(String fxmlPath, String title) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource(fxmlPath));
            Scene scene = TTLogisticsApp.createSceneWithCSS(root);
            Stage stage = (Stage) loginButton.getScene().getWindow();
            stage.setScene(scene);
            stage.setTitle("TT Logistics - " + title);
            stage.centerOnScreen();
        } catch (Exception e) {
            e.printStackTrace();
            showError("Failed to load screen.");
        }
    }
}