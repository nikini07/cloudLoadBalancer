module com.mycompany.javafxapplication1 {
    
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.graphics;
    requires java.base;
    requires org.json;    
    
    requires java.sql;
    requires mysql.connector.j;
    
    requires org.eclipse.paho.client.mqttv3;
    requires jsch;
    
    opens com.mycompany.javafxapplication1 to javafx.fxml;
    opens com.mycompany.javafxapplication1.network to javafx.fxml;
    exports com.mycompany.javafxapplication1;
}
