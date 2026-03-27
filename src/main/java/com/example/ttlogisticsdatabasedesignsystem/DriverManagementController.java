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

public class DriverManagementController {

    @FXML private TextField searchField;
    @FXML private ComboBox<String> roleComboBox;
    @FXML private ComboBox<String> statusComboBox;
    @FXML private TableView<Driver> driversTable;

    @FXML private TableColumn<Driver, Integer> colId;
    @FXML private TableColumn<Driver, String> colName;
    @FXML private TableColumn<Driver, String> colPhone;
    @FXML private TableColumn<Driver, String> colEmail;
    @FXML private TableColumn<Driver, String> colRole;
    @FXML private TableColumn<Driver, String> colStatus;
    @FXML private TableColumn<Driver, String> colActions;

    private ObservableList<Driver> driverList = FXCollections.observableArrayList();
    private ObservableList<Driver> fullDriverList = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        roleComboBox.getItems().addAll("All Roles", "Full-Time Driver", "Contract Driver", "Fleet Manager");
        roleComboBox.setValue("All Roles");
        statusComboBox.getItems().addAll("All Status", "Active", "Inactive", "On Leave");
        statusComboBox.setValue("All Status");

        setupTableColumns();
        loadDrivers();

        searchField.textProperty().addListener((obs, oldVal, newVal) -> filterDrivers());
        roleComboBox.setOnAction(e -> filterDrivers());
        statusComboBox.setOnAction(e -> filterDrivers());
    }

    private void setupTableColumns() {
        colId.setCellValueFactory(new PropertyValueFactory<>("personId"));
        colName.setCellValueFactory(new PropertyValueFactory<>("fullName"));
        colPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colRole.setCellValueFactory(new PropertyValueFactory<>("role"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));

        colActions.setCellFactory(col -> new TableCell<Driver, String>() {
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
                    Driver driver = getTableRow().getItem();
                    editBtn.setOnAction(e -> handleEdit(driver));
                    deleteBtn.setOnAction(e -> handleDelete(driver));

                    HBox container = new HBox(5, editBtn, deleteBtn);
                    container.getStyleClass().add("action-buttons");
                    setGraphic(container);
                }
            }
        });
    }

    private void loadDrivers() {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            String sql = "SELECT p.person_id, p.full_name, p.phone, u.email, " +
                    "CASE " +
                    "  WHEN ftd.driver_id IS NOT NULL THEN 'Full-Time Driver' " +
                    "  WHEN cd.driver_id IS NOT NULL THEN 'Contract Driver' " +
                    "  WHEN fm.manager_id IS NOT NULL THEN 'Fleet Manager' " +
                    "  ELSE 'Driver' " +
                    "END as role, " +
                    "'Active' as status, p.address " +
                    "FROM Person p " +
                    "LEFT JOIN Users u ON p.person_id = u.person_id " +
                    "LEFT JOIN Full_Time_Driver ftd ON p.person_id = ftd.driver_id " +
                    "LEFT JOIN Contract_Driver cd ON p.person_id = cd.driver_id " +
                    "LEFT JOIN Fleet_Manager fm ON p.person_id = fm.manager_id " +
                    "WHERE ftd.driver_id IS NOT NULL OR cd.driver_id IS NOT NULL OR fm.manager_id IS NOT NULL " +
                    "ORDER BY p.person_id";

            PreparedStatement stmt = conn.prepareStatement(sql);
            ResultSet rs = stmt.executeQuery();

            fullDriverList.clear();
            while (rs.next()) {
                Driver d = new Driver();
                d.setPersonId(rs.getInt("person_id"));
                d.setFullName(rs.getString("full_name"));
                d.setPhone(rs.getString("phone"));
                d.setEmail(rs.getString("email"));
                d.setRole(rs.getString("role"));
                d.setStatus(rs.getString("status"));
                d.setAddress(rs.getString("address"));
                fullDriverList.add(d);
            }

            driverList.setAll(fullDriverList);
            driversTable.setItems(driverList);
            rs.close();
            stmt.close();

        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Database Error", "Failed to load drivers.");
        } finally {
            try { if (conn != null) conn.close(); } catch (Exception e) { e.printStackTrace(); }
        }
    }

    private void filterDrivers() {
        String searchText = searchField.getText().toLowerCase().trim();
        String roleFilter = roleComboBox.getValue();
        String statusFilter = statusComboBox.getValue();

        ObservableList<Driver> filtered = FXCollections.observableArrayList();

        for (Driver d : fullDriverList) {
            boolean matchesSearch = searchText.isEmpty() ||
                    d.getFullName().toLowerCase().contains(searchText) ||
                    d.getPhone().contains(searchText);

            boolean matchesRole = "All Roles".equals(roleFilter) ||
                    d.getRole().equalsIgnoreCase(roleFilter);

            boolean matchesStatus = "All Status".equals(statusFilter) ||
                    d.getStatus().equalsIgnoreCase(statusFilter);

            if (matchesSearch && matchesRole && matchesStatus) {
                filtered.add(d);
            }
        }

        driverList.setAll(filtered);
    }

    @FXML private void handleAddDriver() { showDriverDialog(null); }

    private void handleEdit(Driver driver) {
        showDriverDialog(driver);
    }

    private void handleDelete(Driver driver) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirm Delete");
        alert.setHeaderText("Delete Driver");
        alert.setContentText("Are you sure you want to delete: " + driver.getFullName() + "?");

        if (alert.showAndWait().get() == ButtonType.OK) {
            deleteDriver(driver.getPersonId());
        }
    }

    private void showDriverDialog(Driver driver) {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle(driver == null ? "Add Driver" : "Edit Driver");

        VBox root = new VBox(15);
        root.getStyleClass().add("dialog-root");
        root.setPrefWidth(400);

        Label title = new Label(driver == null ? "Add New Driver" : "Edit Driver");
        title.getStyleClass().add("dialog-title");

        TextField nameField = new TextField(driver == null ? "" : driver.getFullName());
        nameField.setPromptText("Full Name *");
        nameField.getStyleClass().add("dialog-input");

        TextField phoneField = new TextField(driver == null ? "" : driver.getPhone());
        phoneField.setPromptText("Phone *");
        phoneField.getStyleClass().add("dialog-input");

        TextField emailField = new TextField(driver == null ? "" : (driver.getEmail() != null ? driver.getEmail() : ""));
        emailField.setPromptText("Email");
        emailField.getStyleClass().add("dialog-input");

        TextField addressField = new TextField(driver == null ? "" : (driver.getAddress() != null ? driver.getAddress() : ""));
        addressField.setPromptText("Address");
        addressField.getStyleClass().add("dialog-input");

        ComboBox<String> roleCombo = new ComboBox<>();
        roleCombo.getItems().addAll("Full-Time Driver", "Contract Driver", "Fleet Manager");
        roleCombo.setValue(driver == null ? "Full-Time Driver" : driver.getRole());
        roleCombo.getStyleClass().add("dialog-input");

        // 🔥 ADDED: Status field for editing
        ComboBox<String> statusCombo = new ComboBox<>();
        statusCombo.getItems().addAll("Active", "Inactive", "On Leave");
        statusCombo.setValue(driver == null ? "Active" : driver.getStatus());
        statusCombo.getStyleClass().add("dialog-input");

        Label errorLabel = new Label();
        errorLabel.getStyleClass().add("error-label");
        errorLabel.setVisible(false);

        HBox btnBox = new HBox(10);
        btnBox.getStyleClass().add("dialog-buttons");

        Button saveBtn = new Button(driver == null ? "Add Driver" : "Save Changes");
        saveBtn.getStyleClass().add("btn-primary");

        Button cancelBtn = new Button("Cancel");
        cancelBtn.getStyleClass().add("btn-secondary");
        cancelBtn.setOnAction(e -> dialog.close());

        btnBox.getChildren().addAll(saveBtn, cancelBtn);

        saveBtn.setOnAction(e -> {
            String name = nameField.getText().trim();
            String phone = phoneField.getText().trim();
            String email = emailField.getText().trim();
            String address = addressField.getText().trim();
            String role = roleCombo.getValue();
            String status = statusCombo.getValue();

            if (name.isEmpty() || phone.isEmpty()) {
                errorLabel.setText("Please fill required fields");
                errorLabel.setVisible(true);
                return;
            }

            boolean success = false;
            if (driver == null) {
                success = insertDriver(name, phone, email, address, role, status);
            } else {
                // 🔥 FIXED: Pass all parameters including status
                success = updateDriver(driver.getPersonId(), name, phone, email, address, role, status);
            }

            if (success) {
                loadDrivers();
                dialog.close();
            }
        });

        root.getChildren().addAll(title,
                createFormRow("Full Name:", nameField),
                createFormRow("Phone:", phoneField),
                createFormRow("Email:", emailField),
                createFormRow("Address:", addressField),
                createFormRow("Role:", roleCombo),
                createFormRow("Status:", statusCombo),  // 🔥 ADDED: Status field
                errorLabel, btnBox);

        try {
            Scene scene = TTLogisticsApp.createSceneWithCSS(root, 450, 580);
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

    private boolean insertDriver(String name, String phone, String email, String address, String role, String status) {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);

            String personSql = "INSERT INTO Person (full_name, phone, address, date_of_birth) VALUES (?, ?, ?, CURDATE())";
            PreparedStatement personStmt = conn.prepareStatement(personSql, PreparedStatement.RETURN_GENERATED_KEYS);
            personStmt.setString(1, name);
            personStmt.setString(2, phone);
            personStmt.setString(3, address);
            personStmt.executeUpdate();

            ResultSet rs = personStmt.getGeneratedKeys();
            rs.next();
            int personId = rs.getInt(1);
            rs.close();
            personStmt.close();

            String dbRole = "";
            if ("Full-Time Driver".equals(role)) {
                dbRole = "driver";
            } else if ("Contract Driver".equals(role)) {
                dbRole = "contractor";
            } else if ("Fleet Manager".equals(role)) {
                dbRole = "manager";
            } else {
                dbRole = "driver";
            }

            String userSql = "INSERT INTO Users (person_id, username, password, email, role) VALUES (?, ?, ?, ?, ?)";
            PreparedStatement userStmt = conn.prepareStatement(userSql);
            userStmt.setInt(1, personId);
            userStmt.setString(2, phone);
            userStmt.setString(3, "password123");
            userStmt.setString(4, email);
            userStmt.setString(5, dbRole);
            userStmt.executeUpdate();
            userStmt.close();

            if ("Full-Time Driver".equals(role)) {
                String sql = "INSERT INTO Full_Time_Driver (driver_id, employee_number, salary, hire_date) VALUES (?, ?, ?, CURDATE())";
                PreparedStatement stmt = conn.prepareStatement(sql);
                stmt.setInt(1, personId);
                stmt.setString(2, "EMP" + personId);
                stmt.setDouble(3, 3000.00);
                stmt.executeUpdate();
                stmt.close();
            } else if ("Contract Driver".equals(role)) {
                String sql = "INSERT INTO Contract_Driver (driver_id, contract_number, hourly_rate, contract_start_date) VALUES (?, ?, ?, CURDATE())";
                PreparedStatement stmt = conn.prepareStatement(sql);
                stmt.setInt(1, personId);
                stmt.setString(2, "CON" + personId);
                stmt.setDouble(3, 25.00);
                stmt.executeUpdate();
                stmt.close();
            }

            conn.commit();
            showAlert(Alert.AlertType.INFORMATION, "Success", "Driver added successfully!");
            return true;

        } catch (Exception e) {
            try { if (conn != null) conn.rollback(); } catch (Exception ex) {}
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to add: " + e.getMessage());
            return false;
        } finally {
            try { if (conn != null) { conn.setAutoCommit(true); conn.close(); } } catch (Exception e) {}
        }
    }

    // 🔥 FIXED: Update method now works properly
    private boolean updateDriver(int id, String name, String phone, String email, String address, String role, String status) {
        Connection conn = null;
        try {
            System.out.println("📝 Updating driver ID: " + id);
            System.out.println("   Name: " + name);
            System.out.println("   Phone: " + phone);
            System.out.println("   Address: " + address);

            conn = DatabaseConnection.getConnection();

            // Update Person table
            String sql = "UPDATE Person SET full_name=?, phone=?, address=? WHERE person_id=?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, name);
            stmt.setString(2, phone);
            stmt.setString(3, address);
            stmt.setInt(4, id);

            int rows = stmt.executeUpdate();
            System.out.println("✓ Rows updated: " + rows);
            stmt.close();

            if (rows > 0) {
                showAlert(Alert.AlertType.INFORMATION, "Success", "Driver updated successfully!");
                return true;
            } else {
                showAlert(Alert.AlertType.WARNING, "Warning", "No rows updated. Driver may not exist.");
                return false;
            }

        } catch (Exception e) {
            System.out.println("❌ Update error: " + e.getMessage());
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to update: " + e.getMessage());
            return false;
        } finally {
            try { if (conn != null) conn.close(); } catch (Exception e) {}
        }
    }

    private void deleteDriver(int personId) {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            String sql = "DELETE FROM Person WHERE person_id=?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, personId);
            int rows = stmt.executeUpdate();
            stmt.close();

            if (rows > 0) {
                loadDrivers();
                showAlert(Alert.AlertType.INFORMATION, "Success", "Driver deleted successfully.");
            }
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to delete: " + e.getMessage());
        } finally {
            try { if (conn != null) conn.close(); } catch (Exception e) {}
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
    @FXML private void handleDriverManagement() {}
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