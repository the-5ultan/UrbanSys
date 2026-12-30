module com.urbansys {
    requires javafx.controls;
    requires javafx.fxml;
    requires com.fasterxml.jackson.databind;
    requires org.slf4j;
    requires ch.qos.logback.classic;
    exports com.urbansys;
    exports com.urbansys.model;
}
