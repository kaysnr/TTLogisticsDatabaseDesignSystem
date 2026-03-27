package com.example.ttlogisticsdatabasedesignsystem;


// Collections
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

// FXML
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;

// Scene
import javafx.scene.Parent;
import javafx.scene.Scene;

// Controls
import javafx.scene.control.*;

// Cell factories
import javafx.scene.control.cell.PropertyValueFactory;

// 🔥 Layouts (ADD THESE)
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;  // ← THIS WAS MISSING!

// Stage
import javafx.stage.Modality;
import javafx.stage.Stage;

// Database
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

// Date
import java.time.LocalDate;

public class VehicleManagementController {

    @FXML private TextField searchField;
    @FXML private ComboBox<String> filterComboBox;
    @FXML private ComboBox<String> statusComboBox;
    @FXML private TableView<Vehicle> vehiclesTable;

    @FXML private TableColumn<Vehicle, Integer> colId;
    @FXML private TableColumn<Vehicle, String> colReg;
    @FXML private TableColumn<Vehicle, String> colType;
    @FXML private TableColumn<Vehicle, Double> colCapacity;
    @FXML private TableColumn<Vehicle, String> colPurchaseDate;
    @FXML private TableColumn<Vehicle, String> colStatus;
    @FXML private TableColumn<Vehicle, String> colActions;

    private ObservableList<Vehicle> vehicleList = FXCollections.observableArrayList();
    private ObservableList<Vehicle> fullVehicleList = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        filterComboBox.getItems().addAll("All Types", "Truck", "Van", "Car");
        filterComboBox.setValue("All Types");
        statusComboBox.getItems().addAll("All Status", "Available", "In Use", "Maintenance");
        statusComboBox.setValue("All Status");

        setupTableColumns();
        loadVehicles();

        searchField.textProperty().addListener((obs, oldVal, newVal) -> filterVehicles());
        filterComboBox.setOnAction(e -> filterVehicles());
        statusComboBox.setOnAction(e -> filterVehicles());
    }

    private void setupTableColumns() {
        colId.setCellValueFactory(new PropertyValueFactory<>("vehicleId"));
        colReg.setCellValueFactory(new PropertyValueFactory<>("registrationNumber"));
        colType.setCellValueFactory(new PropertyValueFactory<>("vehicleType"));
        colCapacity.setCellValueFactory(new PropertyValueFactory<>("capacity"));
        colPurchaseDate.setCellValueFactory(new PropertyValueFactory<>("purchaseDate"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));

        // Actions column with Edit/Delete buttons (styling via CSS)
        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button editBtn = new Button("Edit");
            private final Button deleteBtn = new Button("Delete");

            {
                editBtn.getStyleClass().add("table-action-btn");
                editBtn.getStyleClass().add("btn-edit");
                editBtn.setPrefWidth(55);
                editBtn.setOnAction(e -> handleEdit(getTableView().getItems().get(getIndex())));

                deleteBtn.getStyleClass().add("table-action-btn");
                deleteBtn.getStyleClass().add("btn-delete");
                deleteBtn.setPrefWidth(65);
                deleteBtn.setOnAction(e -> handleDelete(getTableView().getItems().get(getIndex())));
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    HBox container = new HBox(5, editBtn, deleteBtn);
                    container.getStyleClass().add("action-buttons");
                    setGraphic(container);
                }
            }
        });
    }

    private void loadVehicles() {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            String sql = "SELECT vehicle_id, registration_number, vehicle_type, capacity, purchase_date, status FROM Vehicle ORDER BY vehicle_id";

            PreparedStatement stmt = conn.prepareStatement(sql);
            ResultSet rs = stmt.executeQuery();

            fullVehicleList.clear();
            while (rs.next()) {
                Vehicle v = new Vehicle();
                v.setVehicleId(rs.getInt("vehicle_id"));
                v.setRegistrationNumber(rs.getString("registration_number"));
                v.setVehicleType(rs.getString("vehicle_type"));
                v.setCapacity(rs.getDouble("capacity"));
                v.setPurchaseDate(rs.getString("purchase_date"));
                v.setStatus(rs.getString("status"));
                fullVehicleList.add(v);
            }

            vehicleList.setAll(fullVehicleList);
            vehiclesTable.setItems(vehicleList);
            rs.close();
            stmt.close();

        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Database Error", "Failed to load vehicles.");
        } finally {
            try { if (conn != null) conn.close(); } catch (Exception e) { e.printStackTrace(); }
        }
    }

    private void filterVehicles() {
        String searchText = searchField.getText().toLowerCase().trim();
        String typeFilter = filterComboBox.getValue();
        String statusFilter = statusComboBox.getValue();

        ObservableList<Vehicle> filtered = FXCollections.observableArrayList();

        for (Vehicle v : fullVehicleList) {
            boolean matchesSearch = searchText.isEmpty() ||
                    v.getRegistrationNumber().toLowerCase().contains(searchText) ||
                    v.getVehicleType().toLowerCase().contains(searchText);

            boolean matchesType = "All Types".equals(typeFilter) ||
                    v.getVehicleType().equalsIgnoreCase(typeFilter);

            boolean matchesStatus = "All Status".equals(statusFilter) ||
                    v.getStatus().equalsIgnoreCase(statusFilter.replace(" ", "_"));

            if (matchesSearch && matchesType && matchesStatus) {
                filtered.add(v);
            }
        }

        vehicleList.setAll(filtered);
    }

    @FXML private void handleAddVehicle() { showVehicleDialog(null); }
    private void handleEdit(Vehicle vehicle) { showVehicleDialog(vehicle); }

    private void handleDelete(Vehicle vehicle) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirm Delete");
        alert.setHeaderText("Delete Vehicle");
        alert.setContentText("Are you sure you want to delete vehicle: " + vehicle.getRegistrationNumber() + "?");

        if (alert.showAndWait().get() == ButtonType.OK) {
            deleteVehicle(vehicle.getVehicleId());
        }
    }

    private void showVehicleDialog(Vehicle vehicle) {
        try {
            Stage dialog = new Stage();
            dialog.initModality(Modality.APPLICATION_MODAL);
            dialog.setTitle(vehicle == null ? "Add Vehicle" : "Edit Vehicle");

            VBox root = new VBox(15);
            root.getStyleClass().add("dialog-root");
            root.setPrefWidth(400);

            Label title = new Label(vehicle == null ? "Add New Vehicle" : "Edit Vehicle");
            title.getStyleClass().add("dialog-title");

            TextField regField = new TextField(vehicle == null ? "" : vehicle.getRegistrationNumber());
            regField.setPromptText("Registration Number *");
            regField.getStyleClass().add("dialog-input");

            ComboBox<String> typeCombo = new ComboBox<>();
            typeCombo.getItems().addAll("truck", "van", "car", "motorcycle");
            typeCombo.setValue(vehicle == null ? "truck" : vehicle.getVehicleType());
            typeCombo.getStyleClass().add("dialog-input");

            TextField capacityField = new TextField(vehicle == null ? "" : String.valueOf(vehicle.getCapacity()));
            capacityField.setPromptText("Capacity (kg) *");
            capacityField.getStyleClass().add("dialog-input");
            capacityField.setTextFormatter(new TextFormatter<>(change -> {
                if (change.getControlNewText().matches("\\d*\\.?\\d*")) return change;
                return null;
            }));

            DatePicker datePick = new DatePicker(vehicle == null ? LocalDate.now() : LocalDate.parse(vehicle.getPurchaseDate()));
            datePick.setPromptText("Purchase Date");
            datePick.getStyleClass().add("dialog-input");

            ComboBox<String> statusCombo = new ComboBox<>();
            statusCombo.getItems().addAll("available", "in_use", "maintenance", "retired");
            statusCombo.setValue(vehicle == null ? "available" : vehicle.getStatus());
            statusCombo.getStyleClass().add("dialog-input");

            Label errorLabel = new Label();
            errorLabel.getStyleClass().add("error-label");
            errorLabel.setVisible(false);

            HBox btnBox = new HBox(10);
            btnBox.getStyleClass().add("dialog-buttons");

            Button saveBtn = new Button(vehicle == null ? "Add Vehicle" : "Save Changes");
            saveBtn.getStyleClass().add("btn-primary");

            Button cancelBtn = new Button("Cancel");
            cancelBtn.getStyleClass().add("btn-secondary");
            cancelBtn.setOnAction(e -> dialog.close());

            btnBox.getChildren().addAll(saveBtn, cancelBtn);

            saveBtn.setOnAction(e -> {
                String reg = regField.getText().trim();
                String type = typeCombo.getValue();
                String capText = capacityField.getText().trim();
                LocalDate date = datePick.getValue();
                String status = statusCombo.getValue();

                if (reg.isEmpty() || capText.isEmpty() || date == null) {
                    errorLabel.setText("Please fill all required fields");
                    errorLabel.setVisible(true);
                    return;
                }

                double capacity;
                try {
                    capacity = Double.parseDouble(capText);
                } catch (NumberFormatException ex) {
                    errorLabel.setText("Invalid capacity value");
                    errorLabel.setVisible(true);
                    return;
                }

                if (vehicle == null) {
                    if (insertVehicle(reg, type, capacity, date.toString(), status)) {
                        loadVehicles();
                        dialog.close();
                    }
                } else {
                    if (updateVehicle(vehicle.getVehicleId(), reg, type, capacity, date.toString(), status)) {
                        loadVehicles();
                        dialog.close();
                    }
                }
            });

            root.getChildren().addAll(title,
                    createFormRow("Registration:", regField),
                    createFormRow("Type:", typeCombo),
                    createFormRow("Capacity (kg):", capacityField),
                    createFormRow("Purchase Date:", datePick),
                    createFormRow("Status:", statusCombo),
                    errorLabel, btnBox);

            Scene scene = TTLogisticsApp.createSceneWithCSS(root, 450, 520);
            dialog.setScene(scene);
            dialog.centerOnScreen();
            dialog.showAndWait();

        } catch (Exception ex) {
            ex.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to open dialog.");
        }
    }

    private HBox createFormRow(String label, Control field) {
        Label lbl = new Label(label);
        lbl.getStyleClass().add("form-label");
        lbl.setMinWidth(120);
        field.setPrefWidth(250);
        HBox row = new HBox(10, lbl, field);
        row.getStyleClass().add("form-row");
        row.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        return row;
    }

    private boolean insertVehicle(String reg, String type, double capacity, String date, String status) {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            String sql = "INSERT INTO Vehicle (registration_number, vehicle_type, capacity, purchase_date, status) VALUES (?, ?, ?, ?, ?)";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, reg);
            stmt.setString(2, type);
            stmt.setDouble(3, capacity);
            stmt.setString(4, date);
            stmt.setString(5, status);
            int rows = stmt.executeUpdate();
            stmt.close();
            return rows > 0;
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to add vehicle: " + e.getMessage());
            return false;
        } finally {
            try { if (conn != null) conn.close(); } catch (Exception e) { e.printStackTrace(); }
        }
    }

    private boolean updateVehicle(int id, String reg, String type, double capacity, String date, String status) {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            String sql = "UPDATE Vehicle SET registration_number=?, vehicle_type=?, capacity=?, purchase_date=?, status=? WHERE vehicle_id=?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, reg);
            stmt.setString(2, type);
            stmt.setDouble(3, capacity);
            stmt.setString(4, date);
            stmt.setString(5, status);
            stmt.setInt(6, id);
            int rows = stmt.executeUpdate();
            stmt.close();
            return rows > 0;
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to update vehicle: " + e.getMessage());
            return false;
        } finally {
            try { if (conn != null) conn.close(); } catch (Exception e) { e.printStackTrace(); }
        }
    }

    private void deleteVehicle(int vehicleId) {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            String sql = "DELETE FROM Vehicle WHERE vehicle_id=?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, vehicleId);
            int rows = stmt.executeUpdate();
            stmt.close();

            if (rows > 0) {
                loadVehicles();
                showAlert(Alert.AlertType.INFORMATION, "Success", "Vehicle deleted successfully.");
            }
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to delete vehicle: " + e.getMessage());
        } finally {
            try { if (conn != null) conn.close(); } catch (Exception e) { e.printStackTrace(); }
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
    @FXML private void handleVehicleManagement() {}
    @FXML private void handleDriverManagement() { switchScene("/com/example/ttlogisticsdatabasedesignsystem/driver_management.fxml", "Driver Management"); }
    @FXML private void handleTripManagement() { switchScene("/com/example/ttlogisticsdatabasedesignsystem/trip_management.fxml", "Trip Management"); }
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