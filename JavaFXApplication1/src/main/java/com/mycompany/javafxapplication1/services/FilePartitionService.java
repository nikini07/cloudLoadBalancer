/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.javafxapplication1.services;

import com.mycompany.javafxapplication1.AppConfig;
import com.mycompany.javafxapplication1.ContainerConfig;
import com.mycompany.javafxapplication1.MySQLManager;
import com.mycompany.javafxapplication1.FileMetadata;
import com.mycompany.javafxapplication1.ChunkLocation;
import com.mycompany.javafxapplication1.network.FileServerConnector;
import com.mycompany.javafxapplication1.network.MQTTManager;
import org.json.JSONObject;
import org.eclipse.paho.client.mqttv3.MqttException;
import java.io.*;
import java.nio.file.*;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

/**
 * @author ntu-user
 */
public class FilePartitionService {

    private FileChunker fileChunker;
    private EncryptionManager encryptionManager;
    private MQTTManager mqttManager;
    private String storageDirectory;
    private List<FileServerConnector> fileServers;
    private List<String> fileServerHosts;
    private int nextServerIndex;
    private PerformanceMetrics metrics;
    private MySQLManager mysqlManager;
    private Map<String, FileServerConnector> fileServerMap = new HashMap<>();
    private final Map<String, ReentrantLock> fileLocks = new ConcurrentHashMap<>();

    public FilePartitionService(String encryptionPassword, String mqttBroker) throws Exception {
        this.fileChunker = new FileChunker();
        this.encryptionManager = new EncryptionManager(encryptionPassword);
        this.storageDirectory = "/home/ntu-user/partition_temp/";
        this.fileServers = new ArrayList<>();
        this.fileServerHosts = new ArrayList<>();
        this.nextServerIndex = 0;
        this.metrics = new PerformanceMetrics();

        // MySQL connection
        this.mysqlManager = new MySQLManager(AppConfig.MYSQL_PASSWORD);

        new File(storageDirectory).mkdirs();

        this.mqttManager = new MQTTManager(mqttBroker, "FilePartitionService-" + System.currentTimeMillis());

        System.out.println("File Partition Service initialized");
        System.out.println("Storage: " + storageDirectory);
        System.out.println("MQTT Broker: " + mqttBroker);

        setupMQTTSubscriptions();
        startHealthPublisher();
    }

    private void setupMQTTSubscriptions() throws MqttException {
        mqttManager.subscribe("partition/task", (message) -> {
            handlePartitionTask(message);
        });

        System.out.println("MQTT subscriptions configured");
    }

    private void handlePartitionTask(JSONObject message) {
        try {
            String jobId = message.getString("job_id");
            String operation = message.getString("operation");
            String fileName = message.getString("file_name");
            String filePath = message.getString("file_path");
            String owner = message.getString("owner");
            int fileId = message.optInt("file_id", -1);

            System.out.println("\nPartition task received");
            System.out.println("Job ID: " + jobId);
            System.out.println("Operation: " + operation);
            System.out.println("File: " + fileName);

            boolean success = false;
            String details = "";

            switch (operation) {
                case "UPLOAD":
                    File file = new File(filePath);
                    if (file.exists()) {
                        success = processAndDistributeFile(file, owner, fileId);
                        details = success ? "File uploaded successfully" : "Upload failed";
                    } else {
                        details = "File not found: " + filePath;
                        System.err.println(details);
                    }
                    break;

                case "DOWNLOAD":
                    success = handleDownload(fileId, owner, filePath, fileName);
                    details = success ? "File downloaded successfully" : "Download failed";
                    break;

                case "DELETE":
                    success = handleDelete(fileId, owner, fileName);
                    details = success ? "File deleted successfully" : "Delete failed";
                    break;

                case "UPDATE":
                    success = handleUpdate(fileId, owner, filePath, fileName);
                    details = success ? "File updated successfully" : "Update failed";
                    break;
            }

            sendCompletionNotification(jobId, success ? "SUCCESS" : "FAILED", details, fileId, operation);

        } catch (Exception e) {
            System.err.println("Error handling partition task: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void sendCompletionNotification(String jobId, String status, String details, int fileId, String operation) {
        try {
            JSONObject completion = new JSONObject();
            completion.put("job_id", jobId);
            completion.put("status", status);
            completion.put("details", details);
            completion.put("file_id", fileId);
            completion.put("operation", operation);
            completion.put("timestamp", System.currentTimeMillis());

            mqttManager.publish("partition/complete", completion);
            System.out.println("Completion notification sent to Load Balancer");
            
        } catch (Exception e) {
            System.err.println("Error sending completion: " + e.getMessage());
        }
    }

    public void registerFileServer(String hostname, int port, String username, String password) {
        FileServerConnector server = new FileServerConnector(hostname, port, username, password);
        fileServers.add(server);
        fileServerHosts.add(hostname);
        fileServerMap.put(hostname, server);
        System.out.println("Registered file server: " + hostname);
    }

    private ReentrantLock getLock(String owner, String fileName) {
        String key = owner + ":" + fileName;
        return fileLocks.computeIfAbsent(key, k -> new ReentrantLock());
    }

    private List<Integer> getHealthyServerIndexes() {
        List<Integer> healthy = new ArrayList<>();
        for (int i = 0; i < fileServers.size(); i++) {
            FileServerConnector server = fileServers.get(i);
            if (server.isServerHealthy()) {
                healthy.add(i);
            }
        }
        return healthy;
    }

    public boolean processAndDistributeFile(File file, String owner, int fileId) {
        long startTime = System.currentTimeMillis();
        ReentrantLock lock = getLock(owner, file.getName());
        lock.lock();

        try {
            System.out.println("\n========== FILE PARTITION SERVICE ==========");
            System.out.println("File: " + file.getName());
            System.out.println("Size: " + file.length() + " bytes");
            System.out.println("Owner: " + owner);

            List<Integer> healthyServers = getHealthyServerIndexes();
            if (healthyServers.isEmpty()) {
                System.err.println("No healthy file servers available");
                return false;
            }

            // STEP 1: Chunk the file
            System.out.println("\n--- Chunking File ---");
            List<FileChunk> chunks = fileChunker.splitFile(file);
            System.out.println("Created " + chunks.size() + " chunks");

            if (fileId > 0) {
                mysqlManager.updateFileMetadata(fileId, file.length(), chunks.size());
            }

            // STEP 2: Encrypt chunks
            System.out.println("\n--- Encrypting Chunks ---");
            for (int i = 0; i < chunks.size(); i++) {
                FileChunk chunk = chunks.get(i);
                byte[] encryptedData = encryptionManager.encryptData(chunk.getData());
                chunk.setData(encryptedData);
                System.out.println("Chunk " + i + " encrypted: " + encryptedData.length + " bytes");
            }

            // STEP 3: Save chunks to temp files
            System.out.println("\n--- Saving Encrypted Chunks ---");
            List<String> tempPaths = new ArrayList<>();
            for (int i = 0; i < chunks.size(); i++) {
                FileChunk chunk = chunks.get(i);
                String tempPath = storageDirectory + file.getName() + "_chunk_" + i + ".enc";

                Files.write(Paths.get(tempPath), chunk.getData());
                tempPaths.add(tempPath);
                System.out.println("Chunk " + i + " saved: " + tempPath);
            }

            // STEP 4: Distribute chunks to servers
            System.out.println("\n--- Distributing to File Servers ---");
            for (int i = 0; i < tempPaths.size(); i++) {
                String tempPath = tempPaths.get(i);
                boolean transferred = false;

                List<Integer> available = new ArrayList<>(healthyServers);
                while (!available.isEmpty() && !transferred) {
                    int pick = nextServerIndex % available.size();
                    int healthyIndex = available.get(pick);
                    FileServerConnector targetServer = fileServers.get(healthyIndex);
                    String targetHost = fileServerHosts.get(healthyIndex);

                    String remotePath = "/home/ntu-user/storage/" + owner + "/" +
                            file.getName() + "_chunk_" + i + ".enc";

                    System.out.println("Transferring chunk " + i + " to " + targetHost + "...");
                    transferred = targetServer.transferFile(tempPath, remotePath);

                    if (transferred) {
                        System.out.println("Chunk " + i + " transferred successfully");
                        new File(tempPath).delete();

                        // Save chunk metadata to MySQL
                        if (fileId > 0) {
                            mysqlManager.addChunkInfo(
                                fileId,
                                i,
                                chunks.get(i).getData().length,
                                targetHost,
                                String.valueOf(chunks.get(i).getChecksum()),
                                remotePath
                            );
                        }
                        nextServerIndex++;
                    } else {
                        System.err.println("Chunk " + i + " transfer failed on " + targetHost);
                        available.remove(pick);
                    }
                }

                if (!transferred) {
                    System.err.println("No healthy file servers available for chunk " + i);
                    return false;
                }
            }

            System.out.println("\nPartition & Distribution Complete!");
            System.out.println("============================================\n");

            long duration = System.currentTimeMillis() - startTime;
            metrics.recordOperation("PARTITION", file.getName(), file.length(), duration, true);
            System.out.println("Metrics: PARTITION - " + file.getName() + " (" + duration + "ms) - SUCCESS");

            return true;

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        } finally {
            lock.unlock();
        }
    }

    private int resolveFileId(int fileId, String owner, String fileName) throws Exception {
        if (fileId > 0) return fileId;
        int ownerId = mysqlManager.getUserId(owner);
        if (ownerId <= 0) return -1;
        return mysqlManager.getFileIdByName(ownerId, fileName);
    }

    private boolean handleDownload(int fileId, String owner, String targetPath, String fileName) {
        ReentrantLock lock = getLock(owner, fileName);
        lock.lock();
        try {
            int resolvedId = resolveFileId(fileId, owner, fileName);
            if (resolvedId <= 0) return false;

            FileMetadata meta = mysqlManager.getFileMetadataById(resolvedId);
            if (meta == null) return false;

            List<ChunkLocation> chunks = mysqlManager.getChunkLocations(resolvedId);
            if (chunks.isEmpty()) return false;

            List<FileChunk> decryptedChunks = new ArrayList<>();
            for (ChunkLocation c : chunks) {
                FileServerConnector server = fileServerMap.get(c.getServerLocation());
                if (server == null) return false;
                if (!server.isServerHealthy()) return false;

                byte[] encrypted = server.retrieveFile(c.getStoragePath());
                if (encrypted == null) return false;

                byte[] decrypted = encryptionManager.decryptData(encrypted);

                long checksum = Long.parseLong(c.getChecksum());
                decryptedChunks.add(new FileChunk(meta.getFileName(), c.getChunkIndex(), decrypted, checksum));
            }

            byte[] fullFile = fileChunker.reassembleChunks(decryptedChunks);
            if (fullFile == null) return false;

            FileOutputStream fos = new FileOutputStream(targetPath);
            fos.write(fullFile);
            fos.close();

            return true;

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        } finally {
            lock.unlock();
        }
    }

    private boolean handleDelete(int fileId, String owner, String fileName) {
        ReentrantLock lock = getLock(owner, fileName);
        lock.lock();
        try {
            int resolvedId = resolveFileId(fileId, owner, fileName);
            if (resolvedId <= 0) return false;

            List<ChunkLocation> chunks = mysqlManager.getChunkLocations(resolvedId);
            for (ChunkLocation c : chunks) {
                FileServerConnector server = fileServerMap.get(c.getServerLocation());
                if (server != null) {
                    if (!server.isServerHealthy()) return false;
                    server.deleteFile(c.getStoragePath());
                }
            }

            int ownerId = mysqlManager.getUserId(owner);
            if (ownerId > 0) {
                mysqlManager.deleteFile(resolvedId, ownerId);
            }

            return true;

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        } finally {
            lock.unlock();
        }
    }

    private boolean handleUpdate(int fileId, String owner, String filePath, String fileName) {
        ReentrantLock lock = getLock(owner, fileName);
        lock.lock();
        try {
            int resolvedId = resolveFileId(fileId, owner, fileName);
            if (resolvedId <= 0) return false;

            boolean removed = deleteChunksOnly(resolvedId);
            if (!removed) return false;

            File file = new File(filePath);
            if (!file.exists()) return false;

            return processAndDistributeFile(file, owner, resolvedId);

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        } finally {
            lock.unlock();
        }
    }

    private boolean deleteChunksOnly(int fileId) {
        try {
            List<ChunkLocation> chunks = mysqlManager.getChunkLocations(fileId);
            for (ChunkLocation c : chunks) {
                FileServerConnector server = fileServerMap.get(c.getServerLocation());
                if (server != null) {
                    if (!server.isServerHealthy()) return false;
                    server.deleteFile(c.getStoragePath());
                }
            }
            mysqlManager.deleteChunksForFile(fileId);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public JSONObject getHealthStatus() {
        JSONObject health = new JSONObject();
        health.put("service", "FilePartition");
        health.put("mqtt_connected", mqttManager.isConnected());

        List<String> servers = new ArrayList<>();
        for (String host : fileServerHosts) {
            servers.add(host);
        }
        health.put("file_servers", servers);
        health.put("timestamp", System.currentTimeMillis());
        return health;
    }

    public boolean isHealthy() {
        for (FileServerConnector server : fileServers) {
            if (!server.isServerHealthy()) {
                return false;
            }
        }
        return mqttManager.isConnected();
    }

    public PerformanceMetrics getMetrics() {
        return metrics;
    }

    public JSONObject getMetricsReport() {
        return metrics.getPerformanceReport();
    }

    private void startHealthPublisher() {
        Thread healthThread = new Thread(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    publishHealthSnapshot();
                    Thread.sleep(10_000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                } catch (Exception e) {
                    // ignore transient errors
                }
            }
            System.out.println("Health publisher stopped");
        });
        healthThread.setDaemon(true);
        healthThread.start();
        System.out.println("✓ Health publisher started (every 10s)");
    }

    private void publishHealthSnapshot() {
        try {
            if (!mqttManager.isConnected()) {
                return;
            }
            JSONObject health = getHealthStatus();
            JSONObject servers = new JSONObject();
            for (String host : fileServerHosts) {
                FileServerConnector server = fileServerMap.get(host);
                boolean ok = server != null && server.isServerHealthy();
                servers.put(host, ok ? "UP" : "DOWN");
            }
            health.put("file_server_health", servers);
            mqttManager.publish("filepartition/health", health);
        } catch (Exception e) {
            // ignore transient errors
        }
    }

    public void shutdown() {
        mqttManager.close();
        System.out.println("File Partition Service shutdown");
    }
}
