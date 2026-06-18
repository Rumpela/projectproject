module com.example.trucksmanagment {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;


    opens com.example.trucksmanagment to javafx.fxml;
    opens com.example.trucksmanagment.models to javafx.base;
    exports com.example.trucksmanagment;
}