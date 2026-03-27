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
import java.time.LocalDate;

public class SignUpController {

    @FXML private TextField fullNameField;
    @FXML private TextField emailField;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private TextField addressField;
    @FXML private TextField phoneField;
    @FXML private DatePicker dobField;
    @FXML private ComboBox<String> roleComboBox;
    @FXML private Label errorMessageLabel;
    @FXML private Button signUpButton;

    @FXML
    public void initialize() {
        roleComboBox.getItems().addAll("driver", "manager", "contractor", "admin");

        // Clear errors when user types
        usernameField.textProperty().addListener((obs, oldVal, newVal) -> hideError());
        emailField.textProperty().addListener((obs, oldVal, newVal) -> hideError());
    }

    @FXML
    private void handleSignUp() {
        String fullName = fullNameField.getText().trim();
        String email = emailField.getText().trim();
        String username = usernameField.getText().trim();
        String password = passwordField.getText();
        String confirmPassword = confirmPasswordField.getText();
        String address = addressField.getText().trim();
        String phone = phoneField.getText().trim();
        LocalDate dob = dobField.getValue();
        String role = roleComboBox.getValue();

        // Validation
        if (fullName.isEmpty() || email.isEmpty() || username.isEmpty() ||
                password.isEmpty() || address.isEmpty() || phone.isEmpty() ||
                dob == null || role == null) {
            showError("Please fill in all fields.");
            return;
        }
        if (!password.equals(confirmPassword)) {
            showError("Passwords do not match.");
            return;
        }
        if (password.length() < 4) {
            showError("Password must be at least 4 characters.");
            return;
        }

        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            if (conn == null) {
                showError("Cannot connect to database.");
                return;
            }

            // 🔥 Check if username already exists
            if (usernameExists(conn, username)) {
                showError("Username already exists. Please choose another.");
                return;
            }

            // 🔥 Check if email already exists
            if (emailExists(conn, email)) {
                showError("Email already registered. Please use another email.");
                return;
            }

            conn.setAutoCommit(false);  // Start transaction

            // 1. Insert into Person table
            String personSQL = "INSERT INTO Person (full_name, address, phone, date_of_birth) VALUES (?, ?, ?, ?)";
            PreparedStatement personStmt = conn.prepareStatement(personSQL, PreparedStatement.RETURN_GENERATED_KEYS);
            personStmt.setString(1, fullName);
            personStmt.setString(2, address);
            personStmt.setString(3, phone);
            personStmt.setDate(4, java.sql.Date.valueOf(dob));
            personStmt.executeUpdate();

            // Get generated person_id
            ResultSet rs = personStmt.getGeneratedKeys();
            if (!rs.next()) {
                throw new Exception("Failed to get generated person_id");
            }
            int personId = rs.getInt(1);
            rs.close();
            personStmt.close();

            // 2. Insert into Users table
            String userSQL = "INSERT INTO Users (person_id, username, password, email, role, is_active) VALUES (?, ?, ?, ?, ?, ?)";
            PreparedStatement userStmt = conn.prepareStatement(userSQL);
            userStmt.setInt(1, personId);
            userStmt.setString(2, username);
            userStmt.setString(3, password);  // Plain text password (as per your setup)
            userStmt.setString(4, email);
            userStmt.setString(5, role.toLowerCase());
            userStmt.setBoolean(6, true);  // is_active = true
            userStmt.executeUpdate();
            userStmt.close();

            conn.commit();  // Commit transaction

            // 🔥 Store full name in session
            SessionManager.setCurrentUserFullName(fullName);
            System.out.println("✅ Registration successful: " + fullName);

            // Success - go to Main Menu
            switchScene("/com/example/ttlogisticsdatabasedesignsystem/main_menu.fxml", "Main Menu");

        } catch (Exception e) {
            try { if (conn != null) conn.rollback(); } catch (Exception ex) {}
            System.out.println("❌ Registration error: " + e.getMessage());
            e.printStackTrace();
            showError("Registration failed: " + e.getMessage());
        } finally {
            try {
                if (conn != null) {
                    conn.setAutoCommit(true);
                    conn.close();
                }
            } catch (Exception e) { e.printStackTrace(); }
        }
    }

    // 🔥 Check if username exists
    private boolean usernameExists(Connection conn, String username) throws Exception {
        String sql = "SELECT COUNT(*) FROM Users WHERE username = ?";
        PreparedStatement stmt = conn.prepareStatement(sql);
        stmt.setString(1, username);
        ResultSet rs = stmt.executeQuery();
        boolean exists = rs.next() && rs.getInt(1) > 0;
        rs.close();
        stmt.close();
        return exists;
    }

    // 🔥 Check if email exists
    private boolean emailExists(Connection conn, String email) throws Exception {
        String sql = "SELECT COUNT(*) FROM Users WHERE email = ?";
        PreparedStatement stmt = conn.prepareStatement(sql);
        stmt.setString(1, email);
        ResultSet rs = stmt.executeQuery();
        boolean exists = rs.next() && rs.getInt(1) > 0;
        rs.close();
        stmt.close();
        return exists;
    }

    @FXML
    private void handleSignIn() {
        switchScene("/com/example/ttlogisticsdatabasedesignsystem/login.fxml", "Login");
    }

    private void showError(String message) {
        errorMessageLabel.setText(message);
        errorMessageLabel.setVisible(true);
    }

    private void hideError() {
        errorMessageLabel.setVisible(false);
    }

    private void switchScene(String fxmlPath, String title) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource(fxmlPath));
            Scene scene = TTLogisticsApp.createSceneWithCSS(root);
            Stage stage = (Stage) signUpButton.getScene().getWindow();
            stage.setScene(scene);
            stage.setTitle("TT Logistics - " + title);
            stage.centerOnScreen();
        } catch (Exception e) {
            e.printStackTrace();
            showError("Failed to load screen.");
        }
    }
}