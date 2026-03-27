package com.example.ttlogisticsdatabasedesignsystem;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;

public class TripManagementController {

    @FXML private TextField searchField;
    @FXML private ComboBox<String> statusComboBox;
    @FXML private DatePicker datePicker;
    @FXML private TableView<Delivery> tripsTable;

    @FXML private TableColumn<Delivery, Integer> colId;
    @FXML private TableColumn<Delivery, String> colDate;
    @FXML private TableColumn<Delivery, String> colOrigin;
    @FXML private TableColumn<Delivery, String> colDestination;
    @FXML private TableColumn<Delivery, String> colClient;
    @FXML private TableColumn<Delivery, String> colVehicle;
    @FXML private TableColumn<Delivery, String> colDriver;
    @FXML private TableColumn<Delivery, String> colStatus;
    @FXML private TableColumn<Delivery, String> colActions;

    private ObservableList<Delivery> tripList = FXCollections.observableArrayList();
    private ObservableList<Delivery> fullTripList = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        statusComboBox.getItems().addAll("All Status", "Scheduled", "In Transit", "Delivered", "Completed", "Cancelled");
        statusComboBox.setValue("All Status");

        setupTableColumns();
        loadTrips();

        searchField.textProperty().addListener((obs, oldVal, newVal) -> filterTrips());
        statusComboBox.setOnAction(e -> filterTrips());
        datePicker.setOnAction(e -> filterTrips());
    }

    private void setupTableColumns() {
        colId.setCellValueFactory(new PropertyValueFactory<>("deliveryId"));
        colDate.setCellValueFactory(new PropertyValueFactory<>("deliveryDate"));
        colOrigin.setCellValueFactory(new PropertyValueFactory<>("origin"));
        colDestination.setCellValueFactory(new PropertyValueFactory<>("destination"));
        colClient.setCellValueFactory(new PropertyValueFactory<>("clientName"));
        colVehicle.setCellValueFactory(new PropertyValueFactory<>("vehicleReg"));
        colDriver.setCellValueFactory(new PropertyValueFactory<>("driverName"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));

        colActions.setCellFactory(col -> new TableCell<Delivery, String>() {
            private final Button editBtn = new Button("Edit");
            private final Button deleteBtn = new Button("Delete");

            {
                editBtn.getStyleClass().addAll("table-action-btn", "btn-edit");
                editBtn.setPrefWidth(55);

                deleteBtn.getStyleClass().addAll("table-action-btn", "btn-delete");
                deleteBtn.setPrefWidth(65);
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getTableRow() == null || getTableRow().getItem() == null) {
                    setGraphic(null);
                } else {
                    Delivery delivery = getTableRow().getItem();
                    editBtn.setOnAction(e -> handleEdit(delivery));
                    deleteBtn.setOnAction(e -> handleDelete(delivery));

                    HBox container = new HBox(5, editBtn, deleteBtn);
                    container.getStyleClass().add("action-buttons");
                    setGraphic(container);
                }
            }
        });
    }

    private void loadTrips() {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            String sql = "SELECT d.delivery_id, d.delivery_date, d.origin, d.destination, " +
                    "d.delivery_status, c.client_name, v.registration_number, " +
                    "(SELECT p.full_name FROM Person p " +
                    " JOIN Driver_Assignment da ON p.person_id = da.person_id " +
                    " WHERE da.delivery_id = d.delivery_id LIMIT 1) as driver_name, " +
                    "d.client_id, d.vehicle_id " +
                    "FROM Delivery d " +
                    "LEFT JOIN Client c ON d.client_id = c.client_id " +
                    "LEFT JOIN Vehicle v ON d.vehicle_id = v.vehicle_id " +
                    "ORDER BY d.delivery_id";

            PreparedStatement stmt = conn.prepareStatement(sql);
            ResultSet rs = stmt.executeQuery();

            fullTripList.clear();
            while (rs.next()) {
                Delivery t = new Delivery();
                t.setDeliveryId(rs.getInt("delivery_id"));
                t.setDeliveryDate(rs.getString("delivery_date"));
                t.setOrigin(rs.getString("origin"));
                t.setDestination(rs.getString("destination"));
                t.setStatus(rs.getString("delivery_status"));
                t.setClientName(rs.getString("client_name"));
                t.setVehicleReg(rs.getString("registration_number"));
                t.setDriverName(rs.getString("driver_name"));
                fullTripList.add(t);
            }

            tripList.setAll(fullTripList);
            tripsTable.setItems(tripList);
            rs.close();
            stmt.close();

        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Database Error", "Failed to load trips.");
        } finally {
            try { if (conn != null) conn.close(); } catch (Exception e) { e.printStackTrace(); }
        }
    }

    private void filterTrips() {
        String searchText = searchField.getText().toLowerCase().trim();
        String statusFilter = statusComboBox.getValue();
        LocalDate dateFilter = datePicker.getValue();

        ObservableList<Delivery> filtered = FXCollections.observableArrayList();

        for (Delivery t : fullTripList) {
            boolean matchesSearch = searchText.isEmpty() ||
                    t.getOrigin().toLowerCase().contains(searchText) ||
                    t.getDestination().toLowerCase().contains(searchText) ||
                    (t.getClientName() != null && t.getClientName().toLowerCase().contains(searchText));

            boolean matchesStatus = "All Status".equals(statusFilter) ||
                    t.getStatus().equalsIgnoreCase(statusFilter.replace(" ", "_"));

            boolean matchesDate = dateFilter == null ||
                    t.getDeliveryDate().equals(dateFilter.toString());

            if (matchesSearch && matchesStatus && matchesDate) {
                filtered.add(t);
            }
        }

        tripList.setAll(filtered);
    }

    @FXML private void handleCreateTrip() { showTripDialog(null); }

    private void handleEdit(Delivery delivery) {
        showTripDialog(delivery);
    }

    private void handleDelete(Delivery delivery) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirm Delete");
        alert.setHeaderText("Delete Trip");
        alert.setContentText("Are you sure you want to delete trip from " + delivery.getOrigin() + " to " + delivery.getDestination() + "?");

        if (alert.showAndWait().get() == ButtonType.OK) {
            deleteTrip(delivery.getDeliveryId());
        }
    }

    private void showTripDialog(Delivery delivery) {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle(delivery == null ? "Create Trip" : "Edit Trip");

        VBox root = new VBox(15);
        root.getStyleClass().add("dialog-root");
        root.setPrefWidth(500);

        Label title = new Label(delivery == null ? "Create New Trip" : "Edit Trip");
        title.getStyleClass().add("dialog-title");

        // Delivery Date
        DatePicker dateField = new DatePicker(delivery == null ? LocalDate.now() : LocalDate.parse(delivery.getDeliveryDate()));
        dateField.setPromptText("Delivery Date *");
        dateField.getStyleClass().add("dialog-input");

        // Origin
        TextField originField = new TextField(delivery == null ? "" : delivery.getOrigin());
        originField.setPromptText("Origin *");
        originField.getStyleClass().add("dialog-input");

        // Destination
        TextField destinationField = new TextField(delivery == null ? "" : delivery.getDestination());
        destinationField.setPromptText("Destination *");
        destinationField.getStyleClass().add("dialog-input");

        // 🔥 ADDED: Client Selection
        ComboBox<String> clientCombo = new ComboBox<>();
        clientCombo.getItems().addAll(getClients());
        clientCombo.setPromptText("Select Client *");
        clientCombo.getStyleClass().add("dialog-input");
        if (delivery != null && delivery.getClientName() != null) {
            clientCombo.setValue(delivery.getClientName());
        }

        // Vehicle Selection
        ComboBox<String> vehicleCombo = new ComboBox<>();
        vehicleCombo.getItems().addAll(getVehicles());
        vehicleCombo.setPromptText("Select Vehicle *");
        vehicleCombo.getStyleClass().add("dialog-input");
        if (delivery != null && delivery.getVehicleReg() != null) {
            vehicleCombo.setValue(delivery.getVehicleReg());
        }

        // Driver Selection
        ComboBox<String> driverCombo = new ComboBox<>();
        driverCombo.getItems().addAll(getDrivers());
        driverCombo.setPromptText("Select Driver *");
        driverCombo.getStyleClass().add("dialog-input");
        if (delivery != null && delivery.getDriverName() != null) {
            driverCombo.setValue(delivery.getDriverName());
        }

        // Status
        ComboBox<String> statusCombo = new ComboBox<>();
        statusCombo.getItems().addAll("Scheduled", "In Transit", "Delivered", "Completed", "Cancelled");
        statusCombo.setValue(delivery == null ? "Scheduled" : delivery.getStatus());
        statusCombo.getStyleClass().add("dialog-input");

        Label errorLabel = new Label();
        errorLabel.getStyleClass().add("error-label");
        errorLabel.setVisible(false);

        HBox btnBox = new HBox(10);
        btnBox.getStyleClass().add("dialog-buttons");

        Button saveBtn = new Button(delivery == null ? "Create Trip" : "Save Changes");
        saveBtn.getStyleClass().add("btn-primary");

        Button cancelBtn = new Button("Cancel");
        cancelBtn.getStyleClass().add("btn-secondary");
        cancelBtn.setOnAction(e -> dialog.close());

        btnBox.getChildren().addAll(saveBtn, cancelBtn);

        saveBtn.setOnAction(e -> {
            LocalDate date = dateField.getValue();
            String origin = originField.getText().trim();
            String destination = destinationField.getText().trim();
            String clientName = clientCombo.getValue();
            String vehicleReg = vehicleCombo.getValue();
            String driverName = driverCombo.getValue();
            String status = statusCombo.getValue();

            if (date == null || origin.isEmpty() || destination.isEmpty() ||
                    clientName == null || vehicleReg == null || driverName == null) {
                errorLabel.setText("Please fill all required fields");
                errorLabel.setVisible(true);
                return;
            }

            // Get IDs
            int clientId = getClientId(clientName);
            int vehicleId = getVehicleId(vehicleReg);
            int driverId = getDriverId(driverName);

            if (clientId == -1 || vehicleId == -1 || driverId == -1) {
                errorLabel.setText("Invalid selection");
                errorLabel.setVisible(true);
                return;
            }

            boolean success = false;
            if (delivery == null) {
                success = insertTrip(date.toString(), origin, destination, status, clientId, vehicleId, driverId);
            } else {
                success = updateTrip(delivery.getDeliveryId(), date.toString(), origin, destination, status, clientId, vehicleId, driverId);
            }

            if (success) {
                loadTrips();
                dialog.close();
            }
        });

        root.getChildren().addAll(title,
                createFormRow("Delivery Date:", dateField),
                createFormRow("Origin:", originField),
                createFormRow("Destination:", destinationField),
                createFormRow("Client:", clientCombo),
                createFormRow("Vehicle:", vehicleCombo),
                createFormRow("Driver:", driverCombo),
                createFormRow("Status:", statusCombo),
                errorLabel, btnBox);

        try {
            Scene scene = TTLogisticsApp.createSceneWithCSS(root, 550, 650);
            dialog.setScene(scene);
            dialog.centerOnScreen();
            dialog.showAndWait();
        } catch (Exception ex) {
            ex.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to open dialog.");
        }
    }

    // 🔥 Get list of clients
    private ObservableList<String> getClients() {
        ObservableList<String> clients = FXCollections.observableArrayList();
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            String sql = "SELECT client_name FROM Client ORDER BY client_name";
            PreparedStatement stmt = conn.prepareStatement(sql);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                clients.add(rs.getString("client_name"));
            }
            rs.close();
            stmt.close();
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            try { if (conn != null) conn.close(); } catch (Exception e) {}
        }
        return clients;
    }

    // 🔥 Get list of available vehicles
    private ObservableList<String> getVehicles() {
        ObservableList<String> vehicles = FXCollections.observableArrayList();
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            String sql = "SELECT registration_number FROM Vehicle WHERE status = 'available' OR status = 'in_use'";
            PreparedStatement stmt = conn.prepareStatement(sql);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                vehicles.add(rs.getString("registration_number"));
            }
            rs.close();
            stmt.close();
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            try { if (conn != null) conn.close(); } catch (Exception e) {}
        }
        return vehicles;
    }

    // 🔥 Get list of drivers
    private ObservableList<String> getDrivers() {
        ObservableList<String> drivers = FXCollections.observableArrayList();
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            String sql = "SELECT p.full_name FROM Person p " +
                    "LEFT JOIN Full_Time_Driver ftd ON p.person_id = ftd.driver_id " +
                    "LEFT JOIN Contract_Driver cd ON p.person_id = cd.driver_id " +
                    "WHERE ftd.driver_id IS NOT NULL OR cd.driver_id IS NOT NULL";
            PreparedStatement stmt = conn.prepareStatement(sql);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                drivers.add(rs.getString("full_name"));
            }
            rs.close();
            stmt.close();
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            try { if (conn != null) conn.close(); } catch (Exception e) {}
        }
        return drivers;
    }

    // 🔥 Get client_id from client name
    private int getClientId(String clientName) {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            String sql = "SELECT client_id FROM Client WHERE client_name = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, clientName);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                int id = rs.getInt("client_id");
                rs.close();
                stmt.close();
                return id;
            }
            rs.close();
            stmt.close();
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            try { if (conn != null) conn.close(); } catch (Exception e) {}
        }
        return -1;
    }

    // 🔥 Get vehicle_id from registration number
    private int getVehicleId(String regNumber) {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            String sql = "SELECT vehicle_id FROM Vehicle WHERE registration_number = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, regNumber);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                int id = rs.getInt("vehicle_id");
                rs.close();
                stmt.close();
                return id;
            }
            rs.close();
            stmt.close();
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            try { if (conn != null) conn.close(); } catch (Exception e) {}
        }
        return -1;
    }

    // 🔥 Get person_id from driver name
    private int getDriverId(String driverName) {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            String sql = "SELECT p.person_id FROM Person p WHERE p.full_name = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, driverName);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                int id = rs.getInt("person_id");
                rs.close();
                stmt.close();
                return id;
            }
            rs.close();
            stmt.close();
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            try { if (conn != null) conn.close(); } catch (Exception e) {}
        }
        return -1;
    }

    private HBox createFormRow(String label, Control field) {
        Label lbl = new Label(label);
        lbl.getStyleClass().add("form-label");
        lbl.setMinWidth(120);
        field.setPrefWidth(330);
        HBox row = new HBox(10, lbl, field);
        row.getStyleClass().add("form-row");
        row.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        return row;
    }

    private boolean insertTrip(String date, String origin, String destination, String status, int clientId, int vehicleId, int driverId) {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);

            // 1. Insert into Delivery
            String deliverySql = "INSERT INTO Delivery (delivery_date, origin, destination, delivery_status, client_id, vehicle_id) VALUES (?, ?, ?, ?, ?, ?)";
            PreparedStatement deliveryStmt = conn.prepareStatement(deliverySql, PreparedStatement.RETURN_GENERATED_KEYS);
            deliveryStmt.setString(1, date);
            deliveryStmt.setString(2, origin);
            deliveryStmt.setString(3, destination);
            deliveryStmt.setString(4, status.replace(" ", "_").toLowerCase());
            deliveryStmt.setInt(5, clientId);
            deliveryStmt.setInt(6, vehicleId);
            deliveryStmt.executeUpdate();

            // Get generated delivery_id
            ResultSet rs = deliveryStmt.getGeneratedKeys();
            rs.next();
            int deliveryId = rs.getInt(1);
            rs.close();
            deliveryStmt.close();

            // 2. Insert into Driver_Assignment
            String assignmentSql = "INSERT INTO Driver_Assignment (person_id, delivery_id, role, hours_worked, assigned_date) VALUES (?, ?, ?, ?, NOW())";
            PreparedStatement assignmentStmt = conn.prepareStatement(assignmentSql);
            assignmentStmt.setInt(1, driverId);
            assignmentStmt.setInt(2, deliveryId);
            assignmentStmt.setString(3, "main_driver");
            assignmentStmt.setDouble(4, 0.0);
            assignmentStmt.executeUpdate();
            assignmentStmt.close();

            conn.commit();
            showAlert(Alert.AlertType.INFORMATION, "Success", "Trip created successfully!");
            return true;

        } catch (Exception e) {
            try { if (conn != null) conn.rollback(); } catch (Exception ex) {}
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to create trip: " + e.getMessage());
            return false;
        } finally {
            try { if (conn != null) { conn.setAutoCommit(true); conn.close(); } } catch (Exception e) {}
        }
    }

    private boolean updateTrip(int id, String date, String origin, String destination, String status, int clientId, int vehicleId, int driverId) {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);

            // 1. Update Delivery
            String deliverySql = "UPDATE Delivery SET delivery_date=?, origin=?, destination=?, delivery_status=?, client_id=?, vehicle_id=? WHERE delivery_id=?";
            PreparedStatement deliveryStmt = conn.prepareStatement(deliverySql);
            deliveryStmt.setString(1, date);
            deliveryStmt.setString(2, origin);
            deliveryStmt.setString(3, destination);
            deliveryStmt.setString(4, status.replace(" ", "_").toLowerCase());
            deliveryStmt.setInt(5, clientId);
            deliveryStmt.setInt(6, vehicleId);
            deliveryStmt.setInt(7, id);
            deliveryStmt.executeUpdate();
            deliveryStmt.close();

            // 2. Update or Insert Driver_Assignment
            String checkSql = "SELECT assignment_id FROM Driver_Assignment WHERE delivery_id=?";
            PreparedStatement checkStmt = conn.prepareStatement(checkSql);
            checkStmt.setInt(1, id);
            ResultSet rs = checkStmt.executeQuery();

            if (rs.next()) {
                // Update existing assignment
                String updateSql = "UPDATE Driver_Assignment SET person_id=? WHERE delivery_id=?";
                PreparedStatement updateStmt = conn.prepareStatement(updateSql);
                updateStmt.setInt(1, driverId);
                updateStmt.setInt(2, id);
                updateStmt.executeUpdate();
                updateStmt.close();
            } else {
                // Insert new assignment
                String insertSql = "INSERT INTO Driver_Assignment (person_id, delivery_id, role, hours_worked, assigned_date) VALUES (?, ?, ?, ?, NOW())";
                PreparedStatement insertStmt = conn.prepareStatement(insertSql);
                insertStmt.setInt(1, driverId);
                insertStmt.setInt(2, id);
                insertStmt.setString(3, "main_driver");
                insertStmt.setDouble(4, 0.0);
                insertStmt.executeUpdate();
                insertStmt.close();
            }
            rs.close();
            checkStmt.close();

            conn.commit();
            showAlert(Alert.AlertType.INFORMATION, "Success", "Trip updated successfully!");
            return true;

        } catch (Exception e) {
            try { if (conn != null) conn.rollback(); } catch (Exception ex) {}
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to update trip: " + e.getMessage());
            return false;
        } finally {
            try { if (conn != null) { conn.setAutoCommit(true); conn.close(); } } catch (Exception e) {}
        }
    }

    private void deleteTrip(int deliveryId) {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);

            // 1. Delete Driver_Assignment first
            String assignmentSql = "DELETE FROM Driver_Assignment WHERE delivery_id=?";
            PreparedStatement assignmentStmt = conn.prepareStatement(assignmentSql);
            assignmentStmt.setInt(1, deliveryId);
            assignmentStmt.executeUpdate();
            assignmentStmt.close();

            // 2. Delete Delivery
            String deliverySql = "DELETE FROM Delivery WHERE delivery_id=?";
            PreparedStatement deliveryStmt = conn.prepareStatement(deliverySql);
            deliveryStmt.setInt(1, deliveryId);
            deliveryStmt.executeUpdate();
            deliveryStmt.close();

            conn.commit();
            loadTrips();
            showAlert(Alert.AlertType.INFORMATION, "Success", "Trip deleted successfully.");

        } catch (Exception e) {
            try { if (conn != null) conn.rollback(); } catch (Exception ex) {}
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to delete trip: " + e.getMessage());
        } finally {
            try { if (conn != null) { conn.setAutoCommit(true); conn.close(); } } catch (Exception e) {}
        }
    }

    private void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    @FXML private void handleDashboard() { switchScene("/com/example/ttlogisticsdatabasedesignsystem/main_menu.fxml", "Main Menu"); }
    @FXML private void handleVehicleManagement() { switchScene("/com/example/ttlogisticsdatabasedesignsystem/vehicle_management.fxml", "Vehicle Management"); }
    @FXML private void handleDriverManagement() { switchScene("/com/example/ttlogisticsdatabasedesignsystem/driver_management.fxml", "Driver Management"); }
    @FXML private void handleTripManagement() {}
    @FXML private void handleReports() { switchScene("/com/example/ttlogisticsdatabasedesignsystem/reports.fxml", "Reports"); }
    @FXML private void handleSettings() { showAlert(Alert.AlertType.INFORMATION, "Settings", "Settings page coming soon."); }
    @FXML private void handleLogout() { SessionManager.clear(); switchScene("/com/example/ttlogisticsdatabasedesignsystem/login.fxml", "Login"); }

    private void switchScene(String fxmlPath, String title) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource(fxmlPath));
            Scene scene = TTLogisticsApp.createSceneWithCSS(root);
            Stage stage = (Stage) searchField.getScene().getWindow();
            stage.setScene(scene);
            stage.setTitle("TT Logistics - " + title);
            stage.centerOnScreen();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}