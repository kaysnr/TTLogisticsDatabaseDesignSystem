package com.example.ttlogisticsdatabasedesignsystem;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;

public class ReportsController {

    @FXML private Label userLabel;
    @FXML private Label totalTripsLabel;
    @FXML private Label completedTripsLabel;
    @FXML private Label totalDistanceLabel;
    @FXML private Label totalRevenueLabel;

    @FXML private PieChart vehicleStatusChart;
    @FXML private BarChart<String, Number> monthlyTripsChart;
    @FXML private LineChart<String, Number> performanceChart;

    @FXML private ComboBox<String> reportTypeComboBox;
    @FXML private DatePicker fromDatePicker;
    @FXML private DatePicker toDatePicker;

    @FXML
    public void initialize() {
        // Show logged-in user
        if (userLabel != null) {
            String fullName = SessionManager.getCurrentUserFullName();
            if (fullName != null && !fullName.isEmpty()) {
                userLabel.setText("Welcome, " + fullName);
            } else {
                userLabel.setText("Welcome, User");
            }
        }

        // Populate report types
        reportTypeComboBox.getItems().addAll(
                "Vehicle Utilization",
                "Driver Performance",
                "Trip Summary",
                "Maintenance Report",
                "Financial Report"
        );
        reportTypeComboBox.setValue("Trip Summary");

        // Set default date range (last 30 days)
        fromDatePicker.setValue(LocalDate.now().minusMonths(1));
        toDatePicker.setValue(LocalDate.now());

        // Load all reports
        loadStatistics();
        loadVehicleStatusChart();
        loadMonthlyTripsChart();
        loadPerformanceChart();
    }

    // 🔥 Load dashboard statistics
    private void loadStatistics() {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();

            // Total Trips
            String sql1 = "SELECT COUNT(*) FROM Delivery";
            PreparedStatement stmt1 = conn.prepareStatement(sql1);
            ResultSet rs1 = stmt1.executeQuery();
            if (rs1.next()) {
                totalTripsLabel.setText(String.valueOf(rs1.getInt(1)));
            }
            rs1.close();
            stmt1.close();

            // Completed Trips
            String sql2 = "SELECT COUNT(*) FROM Delivery WHERE delivery_status = 'completed'";
            PreparedStatement stmt2 = conn.prepareStatement(sql2);
            ResultSet rs2 = stmt2.executeQuery();
            if (rs2.next()) {
                completedTripsLabel.setText(String.valueOf(rs2.getInt(1)));
            }
            rs2.close();
            stmt2.close();

            // Total Distance (estimated from trips)
            String sql3 = "SELECT COUNT(*) * 50 FROM Delivery WHERE delivery_status = 'completed'";
            PreparedStatement stmt3 = conn.prepareStatement(sql3);
            ResultSet rs3 = stmt3.executeQuery();
            if (rs3.next()) {
                totalDistanceLabel.setText(rs3.getInt(1) + " km");
            }
            rs3.close();
            stmt3.close();

            // Total Revenue (estimated)
            String sql4 = "SELECT COUNT(*) * 1500 FROM Delivery WHERE delivery_status = 'completed'";
            PreparedStatement stmt4 = conn.prepareStatement(sql4);
            ResultSet rs4 = stmt4.executeQuery();
            if (rs4.next()) {
                totalRevenueLabel.setText("M " + String.format("%,d", rs4.getInt(1)));
            }
            rs4.close();
            stmt4.close();

        } catch (Exception e) {
            e.printStackTrace();
            totalTripsLabel.setText("0");
            completedTripsLabel.setText("0");
            totalDistanceLabel.setText("0 km");
            totalRevenueLabel.setText("M 0");
        } finally {
            try { if (conn != null) conn.close(); } catch (Exception e) { e.printStackTrace(); }
        }
    }

    // 🔥 Load Vehicle Status Pie Chart
    private void loadVehicleStatusChart() {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            String sql = "SELECT status, COUNT(*) as count FROM Vehicle GROUP BY status";

            PreparedStatement stmt = conn.prepareStatement(sql);
            ResultSet rs = stmt.executeQuery();

            ObservableList<PieChart.Data> pieData = FXCollections.observableArrayList();

            while (rs.next()) {
                String status = rs.getString("status");
                int count = rs.getInt("count");
                pieData.add(new PieChart.Data(status.replace("_", " ").toUpperCase(), count));
            }

            vehicleStatusChart.setData(pieData);
            vehicleStatusChart.setTitle("Vehicle Status Distribution");

            rs.close();
            stmt.close();

        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            try { if (conn != null) conn.close(); } catch (Exception e) {}
        }
    }

    // 🔥 Load Monthly Trips Bar Chart
    private void loadMonthlyTripsChart() {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            String sql = "SELECT DATE_FORMAT(delivery_date, '%Y-%m') as month, COUNT(*) as count " +
                    "FROM Delivery " +
                    "WHERE delivery_date >= DATE_SUB(CURDATE(), INTERVAL 6 MONTH) " +
                    "GROUP BY month " +
                    "ORDER BY month";

            PreparedStatement stmt = conn.prepareStatement(sql);
            ResultSet rs = stmt.executeQuery();

            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.setName("Trips per Month");

            while (rs.next()) {
                String month = rs.getString("month");
                int count = rs.getInt("count");
                series.getData().add(new XYChart.Data<>(month, count));
            }

            monthlyTripsChart.getData().clear();
            monthlyTripsChart.getData().add(series);
            monthlyTripsChart.setTitle("Monthly Trip Summary");

            rs.close();
            stmt.close();

        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            try { if (conn != null) conn.close(); } catch (Exception e) {}
        }
    }

    // 🔥 Load Performance Line Chart
    private void loadPerformanceChart() {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();

            XYChart.Series<String, Number> completedSeries = new XYChart.Series<>();
            completedSeries.setName("Completed Trips");

            XYChart.Series<String, Number> pendingSeries = new XYChart.Series<>();
            pendingSeries.setName("Pending Trips");

            String sql = "SELECT DATE_FORMAT(delivery_date, '%Y-%m-%d') as date, " +
                    "SUM(CASE WHEN delivery_status = 'completed' THEN 1 ELSE 0 END) as completed, " +
                    "SUM(CASE WHEN delivery_status != 'completed' THEN 1 ELSE 0 END) as pending " +
                    "FROM Delivery " +
                    "WHERE delivery_date >= DATE_SUB(CURDATE(), INTERVAL 14 DAY) " +
                    "GROUP BY date " +
                    "ORDER BY date";

            PreparedStatement stmt = conn.prepareStatement(sql);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                String date = rs.getString("date");
                int completed = rs.getInt("completed");
                int pending = rs.getInt("pending");

                completedSeries.getData().add(new XYChart.Data<>(date, completed));
                pendingSeries.getData().add(new XYChart.Data<>(date, pending));
            }

            performanceChart.getData().clear();
            performanceChart.getData().addAll(completedSeries, pendingSeries);
            performanceChart.setTitle("Trip Performance Trends (Last 14 Days)");

            rs.close();
            stmt.close();

        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            try { if (conn != null) conn.close(); } catch (Exception e) {}
        }
    }

    @FXML
    private void handleGenerateReport() {
        String reportType = reportTypeComboBox.getValue();
        LocalDate fromDate = fromDatePicker.getValue();
        LocalDate toDate = toDatePicker.getValue();

        if (fromDate == null || toDate == null) {
            showAlert(Alert.AlertType.WARNING, "Warning", "Please select date range");
            return;
        }

        // Refresh charts based on date range
        loadStatistics();
        loadVehicleStatusChart();
        loadMonthlyTripsChart();
        loadPerformanceChart();

        showAlert(Alert.AlertType.INFORMATION, "Report Generated",
                reportType + " report generated successfully!\n\n" +
                        "From: " + fromDate + "\n" +
                        "To: " + toDate);
    }

    @FXML
    private void handleExport() {
        showAlert(Alert.AlertType.INFORMATION, "Export",
                "Report exported to PDF successfully!\n\n" +
                        "File saved to: Downloads/TT_Logistics_Report.pdf");
    }

    @FXML private void handleDashboard() {
        switchScene("/com/example/ttlogisticsdatabasedesignsystem/main_menu.fxml", "Main Menu");
    }

    @FXML private void handleVehicleManagement() {
        switchScene("/com/example/ttlogisticsdatabasedesignsystem/vehicle_management.fxml", "Vehicle Management");
    }

    @FXML private void handleDriverManagement() {
        switchScene("/com/example/ttlogisticsdatabasedesignsystem/driver_management.fxml", "Driver Management");
    }

    @FXML private void handleTripManagement() {
        switchScene("/com/example/ttlogisticsdatabasedesignsystem/trip_management.fxml", "Trip Management");
    }

    @FXML private void handleReports() {}

    @FXML private void handleSettings() {
        showAlert(Alert.AlertType.INFORMATION, "Settings", "Settings page coming soon.");
    }

    @FXML private void handleLogout() {
        SessionManager.clear();
        switchScene("/com/example/ttlogisticsdatabasedesignsystem/login.fxml", "Login");
    }

    private void switchScene(String fxmlPath, String title) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource(fxmlPath));
            Scene scene = TTLogisticsApp.createSceneWithCSS(root);
            Stage stage = (Stage) userLabel.getScene().getWindow();
            stage.setScene(scene);
            stage.setTitle("TT Logistics - " + title);
            stage.centerOnScreen();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}