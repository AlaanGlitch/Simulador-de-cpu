module mx.edu.rivera.alan.simuladordarquitectura {
    requires javafx.controls;
    requires javafx.fxml;

    opens mx.edu.rivera.alan.simuladordarquitectura to javafx.fxml;
    exports mx.edu.rivera.alan.simuladordarquitectura;
}
