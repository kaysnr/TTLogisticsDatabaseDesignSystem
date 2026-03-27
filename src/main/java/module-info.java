module com.example.ttlogisticsdatabasedesignsystem {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;


    opens com.example.ttlogisticsdatabasedesignsystem to javafx.fxml;
    exports com.example.ttlogisticsdatabasedesignsystem;
}