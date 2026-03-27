package com.example.ttlogisticsdatabasedesignsystem;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.stage.Stage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class MainMenuController {

    @FXML private Label userLabel;
    @FXML private Label totalVehiclesLabel;
    @FXML private Label activeDriversLabel;
    @FXML private Label activeTripsLabel;
    @FXML private Label completedTripsLabel;
    @FXML private ListView<String> activityListView;

    @FXML
    public void initialize() {
        // Show logged-in user name from session
        if (userLabel != null) {
            String fullName = SessionManager.getCurrentUserFullName();
            if (fullName != null && !fullName.isEmpty()) {
                userLabel.setText("Welcome, " + fullName);
            } else {
                userLabel.setText("Welcome, User");
            }
        }

        // Load statistics and activities
        loadStatistics();
        loadRecentActivity();
    }

    // 🔥 Load recent activity from database (CSS-styled output)
    private void loadRecentActivity() {
        ObservableList<String> activities = FXCollections.observableArrayList();
        Connection conn = null;

        try {
            conn = DatabaseConnection.getConnection();

            String sql = """
                SELECT delivery_id, origin, destination, delivery_status, delivery_date
                FROM Delivery
                ORDER BY delivery_date DESC, delivery_id DESC
                LIMIT 8
                """;

            PreparedStatement stmt = conn.prepareStatement(sql);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                int id = rs.getInt("delivery_id");
                String origin = rs.getString("origin");
                String dest = rs.getString("destination");
                String status = rs.getString("delivery_status");
                String date = rs.getString("delivery_date");

                //  Format with clean, CSS-friendly strings
                String statusDisplay = formatStatus(status);
                String emoji = getStatusEmoji(status);

                // Format: First line (title), Second line (meta), Third line (date)
                String activity = String.format(
                        "%s Trip #%d: %s → %s\n%s • %s",
                        emoji, id, origin, dest, statusDisplay, date
                );

                activities.add(activity);
            }

            rs.close();
            stmt.close();

            if (activities.isEmpty()) {
                activities.add("📭 No recent activity\nCheck back later for updates");
            }

            activityListView.setItems(activities);

            // 🔥 Add CSS class to ListView for styling
            if (activityListView != null) {
                activityListView.getStyleClass().add("activity-list");
            }

        } catch (Exception e) {
            e.printStackTrace();
            activities.add("⚠️ Unable to load activity");
            activityListView.setItems(activities);
        } finally {
            try { if (conn != null) conn.close(); } catch (Exception e) {}
        }
    }

    // 🔥 Helper: Format status text for display
    private String formatStatus(String status) {
        if (status == null) return "Unknown";
        return switch (status.toLowerCase().replace("_", " ")) {
            case "completed" -> " Completed";
            case "in transit", "in_transit" -> " In Transit";
            case "scheduled" -> " Scheduled";
            case "delivered" -> " Delivered";
            case "cancelled", "canceled" -> " Cancelled";
            default -> " " + capitalize(status);
        };
    }

    // 🔥 Helper: Get emoji for status
    private String getStatusEmoji(String status) {
        if (status == null) return " ";
        return switch (status.toLowerCase()) {
            case "completed" -> " ";
            case "in_transit", "in transit" -> " ";
            case "scheduled" -> " ";
            case "delivered" -> " ";
            case "cancelled", "canceled" -> " ";
            default -> " ";
        };
    }

    // 🔥 Helper: Capitalize first letter
    private String capitalize(String text) {
        if (text == null || text.isEmpty()) return text;
        return text.substring(0, 1).toUpperCase() + text.substring(1).toLowerCase();
    }

    // 🔥 Load dashboard statistics from database
    private void loadStatistics() {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();

            // 1. Total Vehicles
            String sql1 = "SELECT COUNT(*) FROM Vehicle";
            PreparedStatement stmt1 = conn.prepareStatement(sql1);
            ResultSet rs1 = stmt1.executeQuery();
            if (rs1.next()) {
                totalVehiclesLabel.setText(String.valueOf(rs1.getInt(1)));
            }
            rs1.close();
            stmt1.close();

            // 2. Active Drivers (Full-Time + Contract)
            String sql2 = "SELECT COUNT(*) FROM Person p " +
                    "LEFT JOIN Full_Time_Driver ftd ON p.person_id = ftd.driver_id " +
                    "LEFT JOIN Contract_Driver cd ON p.person_id = cd.driver_id " +
                    "WHERE ftd.driver_id IS NOT NULL OR cd.driver_id IS NOT NULL";
            PreparedStatement stmt2 = conn.prepareStatement(sql2);
            ResultSet rs2 = stmt2.executeQuery();
            if (rs2.next()) {
                activeDriversLabel.setText(String.valueOf(rs2.getInt(1)));
            }
            rs2.close();
            stmt2.close();

            // 3. Active Trips (not completed)
            String sql3 = "SELECT COUNT(*) FROM Delivery WHERE delivery_status != 'completed'";
            PreparedStatement stmt3 = conn.prepareStatement(sql3);
            ResultSet rs3 = stmt3.executeQuery();
            if (rs3.next()) {
                activeTripsLabel.setText(String.valueOf(rs3.getInt(1)));
            }
            rs3.close();
            stmt3.close();

            // 4. Completed Trips
            String sql4 = "SELECT COUNT(*) FROM Delivery WHERE delivery_status = 'completed'";
            PreparedStatement stmt4 = conn.prepareStatement(sql4);
            ResultSet rs4 = stmt4.executeQuery();
            if (rs4.next()) {
                completedTripsLabel.setText(String.valueOf(rs4.getInt(1)));
            }
            rs4.close();
            stmt4.close();

        } catch (Exception e) {
            e.printStackTrace();
            totalVehiclesLabel.setText("0");
            activeDriversLabel.setText("0");
            activeTripsLabel.setText("0");
            completedTripsLabel.setText("0");
        } finally {
            try { if (conn != null) conn.close(); } catch (Exception e) { e.printStackTrace(); }
        }
    }

    // Public method to refresh statistics
    public void refreshStatistics() {
        loadStatistics();
        loadRecentActivity();
    }

    // 🔥 Navigation handlers
    @FXML private void handleDashboard() { refreshStatistics(); }

    @FXML private void handleVehicleManagement() {
        switchScene("/com/example/ttlogisticsdatabasedesignsystem/vehicle_management.fxml", "Vehicle Management");
    }

    @FXML private void handleDriverManagement() {
        switchScene("/com/example/ttlogisticsdatabasedesignsystem/driver_management.fxml", "Driver Management");
    }

    @FXML private void handleTripManagement() {
        switchScene("/com/example/ttlogisticsdatabasedesignsystem/trip_management.fxml", "Trip Management");
    }

    @FXML private void handleReports() {
        switchScene("/com/example/ttlogisticsdatabasedesignsystem/reports.fxml", "Reports");
    }

    @FXML private void handleSettings() {
        showAlert("Settings", "Settings page coming soon.");
    }

    @FXML private void handleLogout() {
        SessionManager.clear();
        switchScene("/com/example/ttlogisticsdatabasedesignsystem/login.fxml", "Login");
    }

    // 🔥 Helper method to switch scenes
    private void switchScene(String fxmlPath, String title) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Parent root = loader.load();

            // If navigating to main menu, refresh stats
            if (fxmlPath.contains("main_menu")) {
                MainMenuController controller = loader.getController();
                if (controller != null) {
                    controller.refreshStatistics();
                }
            }

            Scene scene = TTLogisticsApp.createSceneWithCSS(root);
            Stage stage = (Stage) userLabel.getScene().getWindow();
            stage.setScene(scene);
            stage.setTitle("TT Logistics - " + title);
            stage.centerOnScreen();
        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Error", "Failed to load screen: " + e.getMessage());
        }
    }

    //  Helper method to show alerts
    private void showAlert(String title, String message) {
        javafx.scene.control.Alert alert = new javafx.scene.control.Alert(
                javafx.scene.control.Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}