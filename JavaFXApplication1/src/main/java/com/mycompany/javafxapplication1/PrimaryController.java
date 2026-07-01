package com.mycompany.javafxapplication1;

import java.util.Optional;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.event.ActionEvent;
import javafx.fxml.FXMLLoader;
import javafx.scene.Group;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.ButtonType;
import javafx.stage.Stage;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.paint.Color;

/**
 * @author ntu-user
 */
public class PrimaryController {

    @FXML
    private Button registerBtn;

    @FXML
    private TextField userTextField;

    @FXML
    private PasswordField passPasswordField;

    @FXML
    private void registerBtnHandler(ActionEvent event) {
        Stage secondaryStage = new Stage();
        Stage primaryStage = (Stage) registerBtn.getScene().getWindow();
        DB myObj = new DB();
        try {
            FXMLLoader loader = new FXMLLoader();
            loader.setLocation(getClass().getResource("register.fxml"));
            Parent root = loader.load();
            Scene scene = new Scene(root, 640, 480);
            secondaryStage.setScene(scene);
            secondaryStage.setTitle("Register a new User");
            secondaryStage.show();
            primaryStage.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    private void dialogue(String headerMsg, String contentMsg) {
        Stage secondaryStage = new Stage();
        Group root = new Group();
        Scene scene = new Scene(root, 300, 300, Color.DARKGRAY);

        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Confirmation Dialog");
        alert.setHeaderText(headerMsg);
        alert.setContentText(contentMsg);

        Optional<ButtonType> result = alert.showAndWait();
    }

    @FXML
    private void switchToSecondary() {
        Stage secondaryStage = new Stage();
        Stage primaryStage = (Stage) registerBtn.getScene().getWindow();
        try {
            String username = userTextField.getText();
            String password = passPasswordField.getText();
            if (username == null || username.trim().isEmpty() || password == null || password.trim().isEmpty()) {
                dialogue("Missing Credentials", "Please enter username and password.");
                return;
            }

            DB sqlite = new DB();
            boolean isValid = sqlite.validateUser(username, password);
            if (!isValid) {
                try {
                    DatabaseSyncManager syncManager = new DatabaseSyncManager(AppConfig.MYSQL_PASSWORD);
                    int userId = syncManager.getMySQLManager().getUserId(username);
                    if (userId > 0) {
                        syncManager.getMySQLManager().logUserAction(userId, "LOGIN_FAILED", "users", userId, "Invalid password");
                    }
                } catch (Exception e) {
                    // ignore logging failure
                }
                dialogue("Invalid User Name / Password", "Please try again!");
                return;
            }

            String role = sqlite.getUserRole(username);
            int mysqlUserId = -1;
            try {
                DatabaseSyncManager syncManager = new DatabaseSyncManager(AppConfig.MYSQL_PASSWORD);
                syncManager.syncUserLogin(username);
                mysqlUserId = syncManager.getMySQLManager().getUserId(username);
                if (mysqlUserId > 0) {
                    syncManager.getMySQLManager().logUserAction(mysqlUserId, "LOGIN_SUCCESS", "users", mysqlUserId, "User logged in");
                }
            } catch (Exception e) {
                // Allow login even if MySQL is down
                System.err.println("Warning: MySQL sync failed on login: " + e.getMessage());
            }

            try {
                sqlite.saveSession(username, role, mysqlUserId);
            } catch (Exception e) {
                System.err.println("Warning: SQLite session save failed: " + e.getMessage());
            }

            SessionData session = new SessionData(username, role, mysqlUserId);
            FXMLLoader loader = new FXMLLoader();
            loader.setLocation(getClass().getResource("secondary.fxml"));
            Parent root = loader.load();
            Scene scene = new Scene(root, 640, 480);
            secondaryStage.setScene(scene);

            secondaryStage.setUserData(session);  // Pass session
            secondaryStage.setTitle("Show Users");

            secondaryStage.show();
            primaryStage.close();

        } catch (Exception e) {
            e.printStackTrace();
            dialogue("Login Error", "Login failed: " + e.getMessage());
        }
    }
}
