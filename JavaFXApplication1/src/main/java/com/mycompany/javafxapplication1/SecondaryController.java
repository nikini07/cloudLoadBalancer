package com.mycompany.javafxapplication1;


import com.mycompany.javafxapplication1.network.MQTTManager;
import com.mycompany.javafxapplication1.services.TerminalEmulator;
import com.mycompany.javafxapplication1.network.FileServerConnector;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.json.JSONObject;
import java.io.*;
import java.net.URL;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;
import javafx.scene.layout.VBox;

/**
 * @author ntu-user
 */
public class SecondaryController implements Initializable {

    @FXML
    private Label txtUsername;
    @FXML
    private Tab tabAdmin;
    @FXML
    private Tab tabShared;
    @FXML
    private TableView<FileRecord> tableView;
    @FXML
    private TableColumn<FileRecord, String> colFileName;
    @FXML
    private TableColumn<FileRecord, String> colFileSize;
    @FXML
    private TableColumn<FileRecord, String> colUploadDate;
    @FXML
    private Button btnUpload;
    @FXML
    private Button btnDownload;
    @FXML
    private Button btnDelete;
    @FXML
    private Button btnUpdate;
    @FXML
    private Button btnNewFile;
    @FXML
    private Button btnShare;
    @FXML
    private Button btnPermissions;
    @FXML
    private Button btnAccountUpdate;
    @FXML
    private Button btnAccountDelete;
    @FXML
    private Button btnRefresh;
    @FXML
    private TableView<SharedFileRecord> tableShared;
    @FXML
    private TableColumn<SharedFileRecord, String> colSharedFile;
    @FXML
    private TableColumn<SharedFileRecord, String> colSharedOwner;
    @FXML
    private TableColumn<SharedFileRecord, String> colSharedPerm;
    @FXML
    private Button btnSharedDownload;
    @FXML
    private Button btnSharedRefresh;
    @FXML
    private TextArea txtTerminal;
    @FXML
    private TextField txtCommand;
    @FXML
    private TextArea txtMetrics;
    @FXML
    private TextArea txtLogs;
    @FXML
    private TableView<UserRecord> tableUsers;
    @FXML
    private TableColumn<UserRecord, String> colAdminUser;
    @FXML
    private TableColumn<UserRecord, String> colAdminRole;
    @FXML
    private TableColumn<UserRecord, String> colAdminLastLogin;
    @FXML
    private TextField txtAdminUser;
    @FXML
    private PasswordField txtAdminPass;
    @FXML
    private ChoiceBox<String> choiceAdminRole;
    @FXML
    private Button btnAdminCreate;
    @FXML
    private Button btnAdminRole;
    @FXML
    private Button btnAdminReset;
    @FXML
    private Button btnAdminDelete;
    
    private SessionData session;
    private String currentUsername;
    private String currentRole;
    private int currentUserId;
    private MQTTManager mqttManager;
    private TerminalEmulator terminal;
    private PauseTransition idleTimer;
    private final int SESSION_TIMEOUT_SECONDS = 1800; // 30 minutes
    private MySQLManager mysqlManager;
    private DB sqliteDb;
    private final SimpleDateFormat dateFmt = new SimpleDateFormat("yyyy-MM-dd HH:mm");
    private volatile int lastWaiting = 0;
    private volatile int lastRunning = 0;
    private volatile int lastCompleted = 0;
    private volatile long lastQueueTimestamp = 0;
    private volatile JSONObject lastMetricsReport = null;
    private volatile JSONObject lastHealthReport = null;
    
    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // Initialize table columns
        setupTableView();
        setupSharedTableView();
        setupAdminTableView();

        // Initialize terminal
        terminal = new TerminalEmulator();
        txtTerminal.appendText(terminal.getPrompt());

        // Initialize MQTT
        initializeMQTT();

        // Delay session init until scene is ready
        Platform.runLater(() -> {
            Stage stage = (Stage) txtUsername.getScene().getWindow();
            session = (SessionData) stage.getUserData();
            if (session != null) {
                currentUsername = session.getUsername();
                currentRole = session.getRole();
                currentUserId = session.getMysqlUserId();
                txtUsername.setText("Welcome, " + currentUsername + "!");
            }

            // Setup DB managers
            sqliteDb = new DB();
            try {
                mysqlManager = new MySQLManager(AppConfig.MYSQL_PASSWORD);
            } catch (SQLException e) {
                showAlert("Database Error", "Failed to connect to MySQL: " + e.getMessage());
            }

            // Admin tab visibility
            boolean isAdmin = "ADMIN".equalsIgnoreCase(currentRole);
            if (tabAdmin != null) {
                tabAdmin.setDisable(!isAdmin);
                tabAdmin.setClosable(false);
                tabAdmin.setDisable(!isAdmin);
            }

            // Setup session timeout
            setupSessionTimeout();

            // Load data
            loadUserFiles();
            loadSharedFiles();
            loadAdminUsers();

            // Start metrics updater
            startMetricsUpdater();

            System.out.println("✓ Secondary Controller initialized for user: " + currentUsername);
            logEvent("Session started for " + currentUsername + " (" + currentRole + ")");
        });
    }
    
    /**
     * Setup table view for file list
     */
    private void setupTableView() {
        colFileName.setCellValueFactory(new PropertyValueFactory<>("fileName"));
        colFileSize.setCellValueFactory(new PropertyValueFactory<>("fileSize"));
        colUploadDate.setCellValueFactory(new PropertyValueFactory<>("uploadDate"));
        
        // Enable row selection
        tableView.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
    }

    private void setupSharedTableView() {
        if (tableShared == null) {
            return;
        }
        colSharedFile.setCellValueFactory(new PropertyValueFactory<>("fileName"));
        colSharedOwner.setCellValueFactory(new PropertyValueFactory<>("owner"));
        colSharedPerm.setCellValueFactory(new PropertyValueFactory<>("permission"));
        tableShared.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
    }

    private void setupAdminTableView() {
        if (tableUsers == null) {
            return;
        }
        colAdminUser.setCellValueFactory(new PropertyValueFactory<>("username"));
        colAdminRole.setCellValueFactory(new PropertyValueFactory<>("role"));
        colAdminLastLogin.setCellValueFactory(new PropertyValueFactory<>("lastLogin"));
        tableUsers.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);

        if (choiceAdminRole != null) {
            choiceAdminRole.getItems().addAll("STANDARD", "ADMIN");
            choiceAdminRole.setValue("STANDARD");
        }
    }
    
    /**
     * Initialize MQTT connection
     */
    private void initializeMQTT() {
        try {
            String mqttBroker = AppConfig.MQTT_BROKER;
            mqttManager = new MQTTManager(mqttBroker, "MainContainer-" + System.currentTimeMillis());
            
            // Subscribe to completion notifications
            mqttManager.subscribe("loadbalancer/complete", (message) -> {
                handleTaskCompletion(message);
            });

            // Subscribe to queue status for metrics
            mqttManager.subscribe("loadbalancer/queue_status", (message) -> {
                updateMetricsFromQueue(message);
            });

            mqttManager.subscribe("loadbalancer/metrics", (message) -> {
                lastMetricsReport = message;
                Platform.runLater(this::updateMetricsDisplay);
            });

            mqttManager.subscribe("filepartition/health", (message) -> {
                lastHealthReport = message;
                Platform.runLater(this::updateMetricsDisplay);
            });
            
            System.out.println("MQTT connected from GUI");
            
        } catch (Exception e) {
            System.err.println("Failed to connect to MQTT: " + e.getMessage());
            showAlert("Warning", "MQTT connection failed. Some features may not work.");
        }
    }
    
    /**
     * Handle task completion from Load Balancer
     */
    private void handleTaskCompletion(JSONObject message) {
        Platform.runLater(() -> {
            String jobId = message.optString("job_id", "unknown");
            String status = message.optString("status", "UNKNOWN");
            String details = message.optString("details", "");
            int fileId = message.optInt("file_id", -1);
            String operation = message.optString("operation", "");

            
            if (status.equals("SUCCESS")) {
                if (fileId > 0 && sqliteDb != null) {
                    try {
                        sqliteDb.updateTempFileStatus(fileId, "SUCCESS");
                    } catch (Exception e) {
                        // ignore local cache failure
                    }
                }
                showInfo("Success", "Operation completed: " + details);
                logEvent(operation + " success: " + details);
                loadUserFiles(); // Refresh file list
            } else if (status.equals("FAILED")) {
                if ("UPLOAD".equalsIgnoreCase(operation) && fileId > 0 && mysqlManager != null && currentUserId > 0) {
                    try {
                        mysqlManager.deleteFile(fileId, currentUserId);
                    } catch (SQLException e) {
                        // ignore cleanup failure
                    }
                    loadUserFiles();
                }
                if (fileId > 0 && sqliteDb != null) {
                    try {
                        sqliteDb.updateTempFileStatus(fileId, "FAILED");
                    } catch (Exception e) {
                        // ignore local cache failure
                    }
                }
                showAlert("Failed", "Operation failed: " + details);
                logEvent(operation + " failed: " + details);
            }
        });
    }
    
    /**
     * Upload file button handler
     */
    @FXML
    private void handleUpload() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select File(s) to Upload");
        fileChooser.setInitialDirectory(new File(System.getProperty("user.home")));
        
        Stage stage = (Stage) btnUpload.getScene().getWindow();
        List<File> selectedFiles = fileChooser.showOpenMultipleDialog(stage);

        if (selectedFiles != null && !selectedFiles.isEmpty()) {
            for (File f : selectedFiles) {
                uploadFile(f);
            }
        }
    }

    /**
     * Create new file with content
     */
    @FXML
    private void handleNewFile() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Create New File");
        dialog.setHeaderText("Enter file name and content");

        TextField nameField = new TextField();
        nameField.setPromptText("filename.txt");
        TextArea contentArea = new TextArea();
        contentArea.setPromptText("File content...");
        contentArea.setPrefRowCount(10);

        VBox box = new VBox(10, new Label("File Name:"), nameField, new Label("Content:"), contentArea);
        dialog.getDialogPane().setContent(box);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.showAndWait().ifPresent(result -> {
            if (result == ButtonType.OK) {
                String fileName = nameField.getText().trim();
                if (fileName.isEmpty()) {
                    showAlert("Invalid Name", "Please enter a file name.");
                    return;
                }
                String content = contentArea.getText();
                File temp = createTempFileWithContent(fileName, content);
                if (temp != null) {
                    uploadFile(temp);
                }
            }
        });
    }

    /**
     * Update file content (delete then upload new content)
     */
    @FXML
    private void handleUpdate() {
        FileRecord selectedFile = tableView.getSelectionModel().getSelectedItem();

        if (selectedFile == null) {
            showAlert("No Selection", "Please select a file to update.");
            return;
        }

        if (!hasPermissionOrOwner(selectedFile.getFileId(), "WRITE")) {
            showAlert("Permission Denied", "You do not have WRITE permission for this file.");
            return;
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select New File Content");
        fileChooser.setInitialDirectory(new File(System.getProperty("user.home")));

        Stage stage = (Stage) btnUpdate.getScene().getWindow();
        File newFile = fileChooser.showOpenDialog(stage);

        if (newFile != null) {
            updateFile(selectedFile, newFile);
        }
    }

    /**
     * Update own username and/or password (standard users).
     */
    @FXML
    private void handleAccountUpdate() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Update Account");
        dialog.setHeaderText("Update your username and/or password");

        TextField usernameField = new TextField();
        usernameField.setPromptText("New username (leave blank to keep)");
        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("New password (leave blank to keep)");

        VBox box = new VBox(10,
                new Label("New Username:"), usernameField,
                new Label("New Password:"), passwordField);
        dialog.getDialogPane().setContent(box);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.showAndWait().ifPresent(result -> {
            if (result != ButtonType.OK) {
                return;
            }

            String newUsername = usernameField.getText().trim();
            String newPassword = passwordField.getText().trim();

            if (newUsername.isEmpty() && newPassword.isEmpty()) {
                showAlert("No Changes", "Please enter a new username or password.");
                return;
            }

            try {
                // Update username if provided
                if (!newUsername.isEmpty()) {
                    if (mysqlManager != null && currentUserId > 0) {
                        mysqlManager.updateUsername(currentUserId, newUsername);
                    }
                    if (sqliteDb != null && currentUsername != null) {
                        sqliteDb.updateUsername(currentUsername, newUsername);
                    }
                    currentUsername = newUsername;
                    txtUsername.setText("Welcome, " + currentUsername + "!");
                }

                // Update password if provided
                if (!newPassword.isEmpty()) {
                    String effectiveUsername = currentUsername;
                    if (sqliteDb != null && effectiveUsername != null) {
                        sqliteDb.updateUserPassword(effectiveUsername, newPassword);
                        String hash = sqliteDb.generateSecurePassword(newPassword);
                        if (mysqlManager != null && currentUserId > 0) {
                            mysqlManager.updateUserPassword(currentUserId, hash);
                        }
                    }
                }

                // Refresh admin list (if visible)
                loadAdminUsers();
                showInfo("Account Updated", "Your account details were updated.");
            } catch (Exception e) {
                showAlert("Update Failed", e.getMessage());
            }
        });
    }

    /**
     * Delete own account.
     */
    @FXML
    private void handleAccountDelete() {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Delete Account");
        confirm.setHeaderText("This will delete your account permanently");
        confirm.setContentText("Are you sure?");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isEmpty() || result.get() != ButtonType.OK) {
            return;
        }

        try {
            if (mysqlManager != null && currentUserId > 0) {
                mysqlManager.deleteUser(currentUserId);
            }
            if (sqliteDb != null && currentUsername != null) {
                sqliteDb.deleteUser(currentUsername);
                sqliteDb.clearSession(currentUsername);
            }
            showInfo("Account Deleted", "Your account has been deleted.");
            handleLogout();
        } catch (Exception e) {
            showAlert("Delete Failed", e.getMessage());
        }
    }
    
    /**
     * Upload file via MQTT
     */
    private void uploadFile(File file) {
        try {
            System.out.println("Uploading file: " + file.getName());
            
            // Step 1: copy file into Partition container via SFTP
            String partitionHost = ContainerConfig.partitionHost();
            FileServerConnector partitionConnector = new FileServerConnector(
                    partitionHost,
                    ContainerConfig.sshPort(),
                    ContainerConfig.sshUser(),
                    ContainerConfig.sshPass()
            );

            String remotePath = "/home/ntu-user/incoming/" + file.getName();
            boolean copied = partitionConnector.transferFile(file.getAbsolutePath(), remotePath);

            if (!copied) {
                showAlert("Upload Failed", "Could not copy file to partition container.");
                return;
            }

            // Step 2: create DB metadata (MySQL)
            int fileId = (int)(System.currentTimeMillis() % 10000);
            if (mysqlManager != null && currentUserId > 0) {
                int chunkCount = (int) Math.ceil((double) file.length() / (1024.0 * 1024.0));
                fileId = mysqlManager.addFileMetadata(
                        file.getName(),
                        file.length(),
                        currentUserId,
                        chunkCount,
                        true
                );
            }
            if (sqliteDb != null) {
                sqliteDb.addTempFileMetadata(fileId, file.getName(), file.length(), currentUsername, "UPLOADING");
            }

            // Step 3: send MQTT upload command with path INSIDE partition container
            JSONObject uploadCmd = new JSONObject();
            uploadCmd.put("file_id", fileId);
            uploadCmd.put("source_file_path", remotePath);
            uploadCmd.put("owner", currentUsername);

            mqttManager.publish("loadbalancer/upload", uploadCmd);
            logEvent("UPLOAD requested: " + file.getName() + " (" + file.length() + " bytes)");

            showInfo("Upload Started",
                "File: " + file.getName() + "\n" +
                "Size: " + formatFileSize(file.length()) + "\n" +
                "Upload in progress...");

        } catch (Exception e) {
            System.err.println("Upload failed: " + e.getMessage());
            e.printStackTrace();
            showAlert("Upload Failed", "Error: " + e.getMessage());
        }
    }

    /**
     * Update file content by deleting old file then uploading new file
     */
    private void updateFile(FileRecord selectedFile, File newFile) {
        try {
            showInfo("Update Started",
                "Old File: " + selectedFile.getFileName() + "\n" +
                "New File: " + newFile.getName() + "\n" +
                "Update in progress...");
            updateFileContent(selectedFile.getFileId(), newFile);

        } catch (Exception e) {
            showAlert("Update Failed", "Error: " + e.getMessage());
        }
    }

    private void updateFileContent(int fileId, File file) throws Exception {
        String partitionHost = ContainerConfig.partitionHost();
        FileServerConnector partitionConnector = new FileServerConnector(
                partitionHost,
                ContainerConfig.sshPort(),
                ContainerConfig.sshUser(),
                ContainerConfig.sshPass()
        );

        String remotePath = "/home/ntu-user/incoming/" + file.getName();
        boolean copied = partitionConnector.transferFile(file.getAbsolutePath(), remotePath);
        if (!copied) {
            showAlert("Update Failed", "Could not copy file to partition container.");
            return;
        }

        if (sqliteDb != null) {
            sqliteDb.updateTempFileStatus(fileId, "UPDATING");
        }

        JSONObject updateCmd = new JSONObject();
        updateCmd.put("file_id", fileId);
        updateCmd.put("source_file_path", remotePath);
        updateCmd.put("owner", currentUsername);

        mqttManager.publish("loadbalancer/update", updateCmd);
        logEvent("UPDATE requested: fileId=" + fileId + " (" + file.getName() + ")");
    }

    private File createTempFileWithContent(String fileName, String content) {
        try {
            File temp = new File(System.getProperty("java.io.tmpdir"), fileName);
            try (FileWriter writer = new FileWriter(temp)) {
                writer.write(content != null ? content : "");
            }
            return temp;
        } catch (IOException e) {
            showAlert("Create Failed", "Could not create file: " + e.getMessage());
            return null;
        }
    }
    
    /**
     * Download file button handler
     */
    @FXML
    private void handleDownload() {
        FileRecord selectedFile = tableView.getSelectionModel().getSelectedItem();
        
        if (selectedFile == null) {
            showAlert("No Selection", "Please select a file to download.");
            return;
        }

        if (!hasPermissionOrOwner(selectedFile.getFileId(), "READ")) {
            showAlert("Permission Denied", "You do not have READ permission for this file.");
            return;
        }
        
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save File As");
        fileChooser.setInitialFileName(selectedFile.getFileName());
        fileChooser.setInitialDirectory(new File(System.getProperty("user.home")));
        
        Stage stage = (Stage) btnDownload.getScene().getWindow();
        File saveLocation = fileChooser.showSaveDialog(stage);
        
        if (saveLocation != null) {
            downloadFile(selectedFile.getFileId(), saveLocation.getAbsolutePath());
        }
    }
    
    /**
     * Download file via MQTT
     */
    private void downloadFile(int fileId, String targetPath) {
        try {
            System.out.println("Downloading file ID: " + fileId);
            
            // Send download command to Load Balancer via MQTT
            JSONObject downloadCmd = new JSONObject();
            downloadCmd.put("file_id", fileId);
            downloadCmd.put("target_file_path", targetPath);
            downloadCmd.put("owner", currentUsername);
            
            mqttManager.publish("loadbalancer/download", downloadCmd);
            logEvent("DOWNLOAD requested: fileId=" + fileId + " -> " + targetPath);
            
            showInfo("Download Started", 
                "File ID: " + fileId + "\n" +
                "Download in progress...");
            
        } catch (Exception e) {
            System.err.println("Download failed: " + e.getMessage());
            e.printStackTrace();
            showAlert("Download Failed", "Error: " + e.getMessage());
        }
    }
    
    /**
     * Delete file button handler
     */
    @FXML
    private void handleDelete() {
        FileRecord selectedFile = tableView.getSelectionModel().getSelectedItem();
        
        if (selectedFile == null) {
            showAlert("No Selection", "Please select a file to delete.");
            return;
        }

        if (!hasPermissionOrOwner(selectedFile.getFileId(), "WRITE")) {
            showAlert("Permission Denied", "You do not have WRITE permission for this file.");
            return;
        }
        
        // Confirm deletion
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Delete");
        confirm.setHeaderText("Delete File");
        confirm.setContentText("Are you sure you want to delete: " + selectedFile.getFileName() + "?");
        
        if (confirm.showAndWait().get() == ButtonType.OK) {
            deleteFile(selectedFile.getFileId());
        }
    }
    
    /**
     * Delete file via MQTT
     */
    private void deleteFile(int fileId) {
        try {
            System.out.println("Deleting file ID: " + fileId);
            
            // Send delete command to Load Balancer via MQTT
            JSONObject deleteCmd = new JSONObject();
            deleteCmd.put("file_id", fileId);
            deleteCmd.put("owner", currentUsername);
            
            mqttManager.publish("loadbalancer/delete", deleteCmd);
            logEvent("DELETE requested: fileId=" + fileId);
            
            showInfo("Delete Started", 
                "File ID: " + fileId + "\n" +
                "Deletion in progress...");
            
        } catch (Exception e) {
            System.err.println("Delete failed: " + e.getMessage());
            e.printStackTrace();
            showAlert("Delete Failed", "Error: " + e.getMessage());
        }
    }
    
    /**
     * Refresh file list button handler
     */
    @FXML
    private void handleRefresh() {
        loadUserFiles();
        showInfo("Refreshed", "File list updated.");
    }

    @FXML
    private void handleShare() {
        FileRecord selectedFile = tableView.getSelectionModel().getSelectedItem();
        if (selectedFile == null) {
            showAlert("No Selection", "Please select a file to share.");
            return;
        }
        if (mysqlManager == null) {
            showAlert("Database Error", "MySQL is not connected.");
            return;
        }
        
        TextInputDialog userDialog = new TextInputDialog();
        userDialog.setTitle("Share File");
        userDialog.setHeaderText("Share with user");
        userDialog.setContentText("Username:");
        userDialog.getEditor().setText("");
        userDialog.showAndWait().ifPresent(targetUser -> {
            if (targetUser.trim().isEmpty()) {
                showAlert("Invalid User", "Username cannot be empty.");
                return;
            }
            
            ChoiceDialog<String> permDialog = new ChoiceDialog<>("READ", "READ", "READ_WRITE");
            permDialog.setTitle("Share File");
            permDialog.setHeaderText("Select permission");
            permDialog.setContentText("Permission:");
            permDialog.showAndWait().ifPresent(permission -> {
                try {
                    int targetUserId = mysqlManager.getUserId(targetUser.trim());
                    if (targetUserId <= 0) {
                        showAlert("User Not Found", "User does not exist in MySQL.");
                        return;
                    }
                    boolean canRead = permission.contains("READ");
                    boolean canWrite = permission.contains("WRITE");
                    mysqlManager.shareFile(selectedFile.getFileId(), currentUserId, targetUserId, canRead, canWrite);
                    showInfo("Shared", "File shared with " + targetUser + " (" + permission + ")");
                    logEvent("SHARE: fileId=" + selectedFile.getFileId() + " to " + targetUser + " (" + permission + ")");
                } catch (SQLException e) {
                    showAlert("Share Failed", "Error: " + e.getMessage());
                }
            });
        });
    }
    
    @FXML
    private void handlePermissions() {
        FileRecord selectedFile = tableView.getSelectionModel().getSelectedItem();
        if (selectedFile == null) {
            showAlert("No Selection", "Please select a file.");
            return;
        }
        if (mysqlManager == null) {
            showAlert("Database Error", "MySQL is not connected.");
            return;
        }
        try {
            StringBuilder sb = new StringBuilder();
            for (UserPermission perm : mysqlManager.getFilePermissions(selectedFile.getFileId())) {
                sb.append(perm.getUsername())
                  .append(" -> ")
                  .append(perm.getPermission())
                  .append("\n");
            }
            if (sb.length() == 0) {
                sb.append("No shared users.");
            }
            showInfo("File Permissions", sb.toString());
            logEvent("VIEW PERMISSIONS: fileId=" + selectedFile.getFileId());
        } catch (SQLException e) {
            showAlert("Error", "Failed to load permissions: " + e.getMessage());
        }
    }
    
    @FXML
    private void handleSharedDownload() {
        if (tableShared == null) {
            return;
        }
        SharedFileRecord selectedFile = tableShared.getSelectionModel().getSelectedItem();
        if (selectedFile == null) {
            showAlert("No Selection", "Please select a shared file to download.");
            return;
        }
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save Shared File As");
        fileChooser.setInitialFileName(selectedFile.getFileName());
        fileChooser.setInitialDirectory(new File(System.getProperty("user.home")));
        Stage stage = (Stage) btnDownload.getScene().getWindow();
        File saveLocation = fileChooser.showSaveDialog(stage);
        if (saveLocation != null) {
            downloadFile(selectedFile.getFileId(), saveLocation.getAbsolutePath());
        }
    }

    @FXML
    private void handleSharedRefresh() {
        loadSharedFiles();
    }
    
    @FXML
    private void handleAdminCreate() {
        if (mysqlManager == null) {
            showAlert("Database Error", "MySQL is not connected.");
            return;
        }
        String username = txtAdminUser.getText().trim();
        String password = txtAdminPass.getText().trim();
        String role = choiceAdminRole != null && choiceAdminRole.getValue() != null ? choiceAdminRole.getValue() : "STANDARD";
        if (username.isEmpty() || password.isEmpty()) {
            showAlert("Invalid Input", "Username and password required.");
            return;
        }
        try {
            DatabaseSyncManager sync = new DatabaseSyncManager(AppConfig.MYSQL_PASSWORD);
            sync.registerUser(username, password, role);
            loadAdminUsers();
            showInfo("User Created", "User " + username + " created.");
            logEvent("ADMIN created user: " + username + " (" + role + ")");
        } catch (Exception e) {
            showAlert("Create Failed", e.getMessage());
        }
    }
    
    @FXML
    private void handleAdminRole() {
        UserRecord selected = tableUsers.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("No Selection", "Select a user.");
            return;
        }
        String role = choiceAdminRole != null && choiceAdminRole.getValue() != null ? choiceAdminRole.getValue() : "STANDARD";
        try {
            DatabaseSyncManager sync = new DatabaseSyncManager(AppConfig.MYSQL_PASSWORD);
            sync.updateUserRole(selected.getUsername(), role);
            loadAdminUsers();
            showInfo("Role Updated", selected.getUsername() + " → " + role);
            logEvent("ADMIN role update: " + selected.getUsername() + " -> " + role);
        } catch (Exception e) {
            showAlert("Update Failed", e.getMessage());
        }
    }
    
    @FXML
    private void handleAdminReset() {
        UserRecord selected = tableUsers.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("No Selection", "Select a user.");
            return;
        }
        String newPassword = txtAdminPass.getText().trim();
        if (newPassword.isEmpty()) {
            showAlert("Invalid Input", "Enter new password.");
            return;
        }
        try {
            DatabaseSyncManager sync = new DatabaseSyncManager(AppConfig.MYSQL_PASSWORD);
            sync.updateUserPassword(selected.getUsername(), newPassword);
            showInfo("Password Updated", "Password reset for " + selected.getUsername());
            logEvent("ADMIN password reset for: " + selected.getUsername());
        } catch (Exception e) {
            showAlert("Reset Failed", e.getMessage());
        }
    }
    
    @FXML
    private void handleAdminDelete() {
        UserRecord selected = tableUsers.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("No Selection", "Select a user.");
            return;
        }
        if ("ADMIN".equalsIgnoreCase(selected.getRole())) {
            showAlert("Not Allowed", "Admins cannot delete admin accounts.");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Delete User");
        confirm.setHeaderText("Delete " + selected.getUsername());
        confirm.setContentText("This will remove the user from both databases.");
        if (confirm.showAndWait().get() == ButtonType.OK) {
            try {
                DatabaseSyncManager sync = new DatabaseSyncManager(AppConfig.MYSQL_PASSWORD);
                sync.deleteUser(selected.getUsername());
                loadAdminUsers();
                showInfo("User Deleted", "Deleted " + selected.getUsername());
                logEvent("ADMIN deleted user: " + selected.getUsername());
            } catch (Exception e) {
                showAlert("Delete Failed", e.getMessage());
            }
        }
    }
    
    /**
     * Load user's files from MySQL
     */
    private void loadUserFiles() {
        ObservableList<FileRecord> files = FXCollections.observableArrayList();
        if (mysqlManager == null || currentUserId <= 0) {
            tableView.setItems(files);
            return;
        }

        try {
            for (FileMetadata fm : mysqlManager.getUserFiles(currentUserId)) {
                String size = formatFileSize(fm.getOriginalSize());
                String date = fm.getUploadDate() != null ? dateFmt.format(fm.getUploadDate()) : "";
                files.add(new FileRecord(fm.getId(), fm.getFileName(), size, date));
            }
        } catch (SQLException e) {
            showAlert("Load Error", "Failed to load files: " + e.getMessage());
        }

        tableView.setItems(files);
        System.out.println("✓ Loaded " + files.size() + " files");
    }

    /**
     * Load files shared with the current user
     */
    private void loadSharedFiles() {
        if (tableShared == null) {
            return;
        }
        ObservableList<SharedFileRecord> files = FXCollections.observableArrayList();
        if (mysqlManager == null || currentUserId <= 0) {
            tableShared.setItems(files);
            return;
        }
        try {
            for (SharedFileInfo sf : mysqlManager.getSharedWithMe(currentUserId)) {
                String perm = sf.canWrite() ? "READ_WRITE" : "READ";
                files.add(new SharedFileRecord(sf.getFileId(), sf.getFileName(), sf.getOwnerName(), perm));
            }
        } catch (SQLException e) {
            showAlert("Load Error", "Failed to load shared files: " + e.getMessage());
        }
        tableShared.setItems(files);
    }
    
    /**
     * Load users for admin tab
     */
    private void loadAdminUsers() {
        if (tableUsers == null || mysqlManager == null) {
            return;
        }
        ObservableList<UserRecord> users = FXCollections.observableArrayList();
        try {
            for (UserInfo ui : mysqlManager.getAllUsers()) {
                if (!"STANDARD".equalsIgnoreCase(ui.getRole())) {
                    continue;
                }
                String lastLogin = ui.getLastLogin() != null ? dateFmt.format(ui.getLastLogin()) : "-";
                users.add(new UserRecord(ui.getId(), ui.getUsername(), ui.getRole(), lastLogin));
            }
        } catch (SQLException e) {
            showAlert("Load Error", "Failed to load users: " + e.getMessage());
        }
        tableUsers.setItems(users);
    }
    
    /**
     * Terminal command handler
     */
    @FXML
    private void handleTerminalCommand() {
        String command = txtCommand.getText().trim();
        
        if (!command.isEmpty()) {
            // Show command
            txtTerminal.appendText(command + "\n");
            
            // Execute command
            String output = terminal.executeCommand(command);
            
            // Show output
            if (!output.isEmpty()) {
                txtTerminal.appendText(output + "\n");
            }
            
            // Show new prompt
            txtTerminal.appendText(terminal.getPrompt());
            
            // Clear input
            txtCommand.clear();
            
            // Scroll to bottom
            txtTerminal.setScrollTop(Double.MAX_VALUE);
        }
    }
    
    /**
     * Start metrics updater (updates every 10 seconds)
     */
    private void startMetricsUpdater() {
        Thread metricsThread = new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(10000); // Every 10 seconds
                    
                    Platform.runLater(() -> {
                        updateMetricsDisplay();
                    });
                    
                } catch (InterruptedException e) {
                    break;
                }
            }
        });
        
        metricsThread.setDaemon(true);
        metricsThread.start();
    }

    /**
     * Update metrics from Load Balancer queue status
     */
    private void updateMetricsFromQueue(JSONObject message) {
        lastWaiting = message.optInt("waiting", 0);
        lastRunning = message.optInt("running", 0);
        lastCompleted = message.optInt("completed", 0);
        lastQueueTimestamp = message.optLong("timestamp", System.currentTimeMillis());
        Platform.runLater(this::updateMetricsDisplay);
    }
    
    /**
     * Update metrics display
     */
    private void updateMetricsDisplay() {
        StringBuilder metrics = new StringBuilder();
        metrics.append("===== SYSTEM METRICS =====\n\n");
        metrics.append("Queue Status:\n");
        metrics.append(" Waiting: " + lastWaiting + "\n");
        metrics.append(" Running: " + lastRunning + "\n");
        metrics.append(" Completed: " + lastCompleted + "\n\n");
        metrics.append("Performance:\n");
        if (lastMetricsReport != null) {
            metrics.append(" Throughput: " + lastMetricsReport.optString("throughput_files_per_sec", "n/a") + " files/sec\n");
            metrics.append(" Avg Time: " + lastMetricsReport.optString("avg_processing_time_ms", "n/a") + " ms\n");
            metrics.append(" Success Rate: " + lastMetricsReport.optString("success_rate_percent", "n/a") + "%\n");
        } else {
            metrics.append(" Throughput: n/a\n");
            metrics.append(" Avg Time: n/a\n");
            metrics.append(" Success Rate: n/a\n");
        }

        metrics.append("\nHealth:\n");
        if (lastHealthReport != null) {
            JSONObject servers = lastHealthReport.optJSONObject("file_server_health");
            if (servers != null) {
                for (String key : servers.keySet()) {
                    metrics.append(" ").append(key).append(" = ").append(servers.optString(key)).append("\n");
                }
            } else {
                metrics.append(" file servers: n/a\n");
            }
        } else {
            metrics.append(" file servers: n/a\n");
        }
        Date ts = lastQueueTimestamp > 0 ? new Date(lastQueueTimestamp) : new Date();
        metrics.append("Updated: " + ts);
        
        txtMetrics.setText(metrics.toString());
    }
    
    /**
     * Setup session timeout
     */
    private void setupSessionTimeout() {
        idleTimer = new PauseTransition(Duration.seconds(SESSION_TIMEOUT_SECONDS));
        
        idleTimer.setOnFinished(event -> {
            System.out.println("Session timeout - logging out user");
            
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Session Expired");
            alert.setHeaderText("Your session has expired");
            alert.setContentText("You have been logged out due to inactivity.");
            alert.showAndWait();
            
            // Return to login
            handleLogout();
        });
        
        // Reset timer on any user interaction
        if (txtUsername.getScene() != null) {
            txtUsername.getScene().setOnMouseMoved(e -> resetIdleTimer());
            txtUsername.getScene().setOnKeyPressed(e -> resetIdleTimer());
            txtUsername.getScene().setOnMouseClicked(e -> resetIdleTimer());
        }
        
        idleTimer.play();
        System.out.println("Session timeout enabled: " + SESSION_TIMEOUT_SECONDS + " seconds");
    }
    
    /**
     * Reset idle timer
     */
    private void resetIdleTimer() {
        if (idleTimer != null) {
            idleTimer.playFromStart();
        }
    }
    
    /**
     * Logout button handler
     */
    @FXML
    private void handleLogout() {
        try {
            // Cleanup MQTT
            if (mqttManager != null) {
                mqttManager.close();
            }
            if (mysqlManager != null) {
                try {
                    if (currentUserId > 0) {
                        mysqlManager.logUserAction(currentUserId, "LOGOUT", "users", currentUserId, "User logged out");
                    }
                } catch (Exception e) {
                    // ignore logging failure
                }
                mysqlManager.close();
            }
            if (sqliteDb != null && currentUsername != null) {
                sqliteDb.clearSession(currentUsername);
            }
            
            // Return to login screen
            Stage stage = (Stage) txtUsername.getScene().getWindow();
            App app = new App();
            app.start(stage);
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    /**
     * Helper: Format file size
     */
    private String formatFileSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.2f KB", bytes / 1024.0);
        if (bytes < 1024 * 1024 * 1024) return String.format("%.2f MB", bytes / (1024.0 * 1024.0));
        return String.format("%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0));
    }
    
    /**
     * Show alert dialog
     */
    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
    
    /**
     * Show info dialog
     */
    private void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void logEvent(String message) {
        if (txtLogs == null) {
            return;
        }
        String ts = new SimpleDateFormat("HH:mm:ss").format(new Date());
        txtLogs.appendText("[" + ts + "] " + message + "\n");
    }

    private boolean hasPermissionOrOwner(int fileId, String requiredPermission) {
        if ("ADMIN".equalsIgnoreCase(currentRole)) {
            return true;
        }
        if (mysqlManager == null || currentUserId <= 0) {
            return false;
        }
        try {
            return mysqlManager.hasPermission(fileId, currentUserId, requiredPermission);
        } catch (SQLException e) {
            return false;
        }
    }
    
    /**
     * File record model for TableView
     */
    public static class FileRecord {
        private int fileId;
        private String fileName;
        private String fileSize;
        private String uploadDate;
        
        public FileRecord(int fileId, String fileName, String fileSize, String uploadDate) {
            this.fileId = fileId;
            this.fileName = fileName;
            this.fileSize = fileSize;
            this.uploadDate = uploadDate;
        }
        
        public int getFileId() { return fileId; }
        public String getFileName() { return fileName; }
        public String getFileSize() { return fileSize; }
        public String getUploadDate() { return uploadDate; }
    }

    public static class SharedFileRecord {
        private int fileId;
        private String fileName;
        private String owner;
        private String permission;

        public SharedFileRecord(int fileId, String fileName, String owner, String permission) {
            this.fileId = fileId;
            this.fileName = fileName;
            this.owner = owner;
            this.permission = permission;
        }

        public int getFileId() { return fileId; }
        public String getFileName() { return fileName; }
        public String getOwner() { return owner; }
        public String getPermission() { return permission; }
    }
    
    public static class UserRecord {
        private int userId;
        private String username;
        private String role;
        private String lastLogin;

        public UserRecord(int userId, String username, String role, String lastLogin) {
            this.userId = userId;
            this.username = username;
            this.role = role;
            this.lastLogin = lastLogin;
        }

        public int getUserId() { return userId; }
        public String getUsername() { return username; }
        public String getRole() { return role; }
        public String getLastLogin() { return lastLogin; }
    }
}
