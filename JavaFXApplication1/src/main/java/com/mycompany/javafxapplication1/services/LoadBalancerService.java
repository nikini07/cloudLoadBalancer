/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.javafxapplication1.services;

import com.mycompany.javafxapplication1.models.Job;
import com.mycompany.javafxapplication1.network.MQTTManager;
import org.json.JSONObject;
import org.eclipse.paho.client.mqttv3.MqttException;
import java.util.*;
import java.util.concurrent.*;

/**
 * 
 * @author ntu-user
 */
public class LoadBalancerService {
    
    private LoadBalancer loadBalancer;
    private MQTTManager mqttManager;
    private Random random;
    private ExecutorService executorService;
    private final int MAX_QUEUE_SIZE = 5;
    private boolean acceptingTasks = true;
    private Map<String, Job> activeJobs; // Track jobs by ID
    private PerformanceMetrics metrics;
    private Deque<Long> submissionTimes;
    private static final long RATE_WINDOW_MS = 10_000;
    private static final int MAX_TASKS_PER_WINDOW = 5;
    
    /**
    * Get performance metrics
    */
   public PerformanceMetrics getMetrics() {
       return metrics;
   }

   /**
    * Get metrics report as JSON
    */
   public JSONObject getMetricsReport() {
       return metrics.getPerformanceReport();
   }

   /**
    * Print metrics summary
    */
   public void printMetrics() {
       System.out.println(metrics.getMetricsSummary());
   }
    
    /**
     * Constructor with MQTT
     * 
     * @param schedulingAlgorithm FCFS, SJF, or RR
     * @param mqttBroker MQTT broker URL (e.g., "tcp://mqtt-broker:1883")
     */
    public LoadBalancerService(String schedulingAlgorithm, String mqttBroker) throws MqttException {
        this.loadBalancer = new LoadBalancer(schedulingAlgorithm);
        this.random = new Random();
        this.executorService = Executors.newFixedThreadPool(4);
        this.activeJobs = new ConcurrentHashMap<>();
        this.metrics = new PerformanceMetrics();
        this.submissionTimes = new ArrayDeque<>();
        
        // Initialize MQTT
        this.mqttManager = new MQTTManager(mqttBroker, "LoadBalancerService-" + System.currentTimeMillis());
        
        System.out.println("Load Balancer Service initialized");
        System.out.println("Scheduling Algorithm: " + schedulingAlgorithm);
        System.out.println("MQTT Broker: " + mqttBroker);
        
        // Setup MQTT subscriptions
        setupMQTTSubscriptions();
        
        // Start status publisher
        startStatusPublisher();
        startMetricsPublisher();
    }
    
    /**
     * Setup MQTT subscriptions
     */
    private void setupMQTTSubscriptions() throws MqttException {
        
        // Upload command from Main
        mqttManager.subscribe("loadbalancer/upload", (message) -> {
            handleUploadCommand(message);
        });
        
        // Download command from Main
        mqttManager.subscribe("loadbalancer/download", (message) -> {
            handleDownloadCommand(message);
        });
        
        // Delete command from Main
        mqttManager.subscribe("loadbalancer/delete", (message) -> {
            handleDeleteCommand(message);
        });

        // Update command from Main
        mqttManager.subscribe("loadbalancer/update", (message) -> {
            handleUpdateCommand(message);
        });

        // Task completion from File Partition
        mqttManager.subscribe("partition/complete", (message) -> {
            handlePartitionComplete(message);
        });
        
        System.out.println("MQTT subscriptions configured");
    }
    
    /**
     * Handle upload command from Main container
     * Message format: {"file_id": 123, "source_file_path": "/path/to/file", "owner": "username"}
     */
    private void handleUploadCommand(JSONObject message) {
        try {
            int fileId = message.getInt("file_id");
            String sourceFilePath = message.getString("source_file_path");
            String owner = message.optString("owner", "unknown");
            
            System.out.println("\nUpload command received");
            System.out.println("File ID: " + fileId);
            System.out.println("Path: " + sourceFilePath);
            
            // Submit task
            String jobId = submitTask("UPLOAD", fileId, sourceFilePath, owner);
            
            if (jobId == null) {
                // Queue full - send rejection
                sendRejection(fileId, "UPLOAD", "Queue full");
            }
            
        } catch (Exception e) {
            System.err.println("Error handling upload: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Handle download command from Main container
     */
    private void handleDownloadCommand(JSONObject message) {
        try {
            int fileId = message.getInt("file_id");
            String targetFilePath = message.getString("target_file_path");
            String owner = message.optString("owner", "unknown");
            
            System.out.println("\nDownload command received");
            System.out.println("File ID: " + fileId);
            
            String jobId = submitTask("DOWNLOAD", fileId, targetFilePath, owner);
            
            if (jobId == null) {
                sendRejection(fileId, "DOWNLOAD", "Queue full");
            }
            
        } catch (Exception e) {
            System.err.println("Error handling download: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Handle delete command from Main container
     */
    private void handleDeleteCommand(JSONObject message) {
        try {
            int fileId = message.getInt("file_id");
            String owner = message.optString("owner", "unknown");
            
            System.out.println("\nDelete command received");
            System.out.println("File ID: " + fileId);
            
            String jobId = submitTask("DELETE", fileId, "", owner);
            
            if (jobId == null) {
                sendRejection(fileId, "DELETE", "Queue full");
            }
            
        } catch (Exception e) {
            System.err.println("Error handling delete: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Handle update command from Main container
     */
    private void handleUpdateCommand(JSONObject message) {
        try {
            int fileId = message.getInt("file_id");
            String sourceFilePath = message.getString("source_file_path");
            String owner = message.optString("owner", "unknown");

            System.out.println("\nUpdate command received");
            System.out.println("File ID: " + fileId);
            System.out.println("Path: " + sourceFilePath);

            String jobId = submitTask("UPDATE", fileId, sourceFilePath, owner);

            if (jobId == null) {
                sendRejection(fileId, "UPDATE", "Queue full");
            }

        } catch (Exception e) {
            System.err.println("Error handling update: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Handle completion notification from File Partition
     */
    private void handlePartitionComplete(JSONObject message) {
        try {
            String jobId = message.getString("job_id");
            String status = message.getString("status");
            String details = message.optString("details", "");
            
            System.out.println("\nPartition complete notification");
            System.out.println("Job ID: " + jobId);
            System.out.println("Status: " + status);
            
            // Mark job as complete
            Job job = activeJobs.get(jobId);
            if (job != null) {
                loadBalancer.completeJob(job);
                activeJobs.remove(jobId);
                
                long duration = System.currentTimeMillis() - job.getArrivalTime();
                metrics.recordOperation(
                job.getOperation(),
                job.getFileName(),
                0, // File size not tracked in Job
                duration,
                status.equals("SUCCESS")
                );
                
                // Send completion to Main
                sendCompletionToMain(jobId, status, details);
            }
            
        } catch (Exception e) {
            System.err.println("Error handling completion: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    
    /**
     * Submit task with backpressure handling
     */
    public String submitTask(String taskType, int fileId, String filePath, String owner) {
        // Rate limiting (Traffic spike handling)
        if (isRateLimited()) {
            System.err.println("RATE LIMITED - Rejecting task (traffic spike)");
            acceptingTasks = false;
            return null;
        }

        // Check queue capacity 
        Map<String, Integer> status = getQueueStatus();
        int totalInQueue = status.get("waiting") + status.get("running");
        
        if (totalInQueue >= MAX_QUEUE_SIZE) {
            System.err.println("QUEUE FULL - Rejecting task (backpressure)");
            System.err.println("Current queue size: " + totalInQueue);
            System.err.println("Max queue size: " + MAX_QUEUE_SIZE);
            acceptingTasks = false;
            return null; // Task rejected
        }
        
        acceptingTasks = true;
        
        System.out.println("\n========== LOAD BALANCER: NEW TASK ==========");
        System.out.println("Task Type: " + taskType);
        System.out.println("File ID: " + fileId);
        System.out.println("Path: " + filePath);
        System.out.println("Owner: " + owner);
        
        // Create job
        String jobId = taskType.toLowerCase() + "-" + fileId + "-" + System.currentTimeMillis();
        int delay = 30 + random.nextInt(61);
        Job job = new Job(jobId, fileId, "file-" + fileId, taskType, owner, estimateDuration(taskType), delay);
        
        // Submit to load balancer (Req #7 - Scheduling)
        loadBalancer.submitJob(job);
        activeJobs.put(jobId, job);
        
        System.out.println("Job submitted: " + jobId);
        System.out.println("Status: " + loadBalancer.getStatus());
        
        System.out.println("============================================\n");
        
        // Process job asynchronously
        executorService.submit(() -> processJob(job, filePath));
        
        return jobId;
    }

    private boolean isRateLimited() {
        long now = System.currentTimeMillis();
        while (!submissionTimes.isEmpty() && (now - submissionTimes.peekFirst()) > RATE_WINDOW_MS) {
            submissionTimes.pollFirst();
        }
        if (submissionTimes.size() >= MAX_TASKS_PER_WINDOW) {
            return true;
        }
        submissionTimes.addLast(now);
        return false;
    }
    
    //Process job - select from queue and send to File Partition
    private void processJob(Job job, String filePath) {
        try {
            
            // Artificial delay (Req #10)
            int delay = job.getArtificialDelaySeconds();
            System.out.println("Simulated processing delay: " + delay + " seconds");
            Thread.sleep(delay * 1000L);
            
            // Select job using scheduling algorithm
            Job selectedJob = loadBalancer.selectNextJob();
            
            if (selectedJob != null && selectedJob.getJobId().equals(job.getJobId())) {
                
                System.out.println("\nProcessing job: " + job.getJobId());
                
                // Send task to File Partition via MQTT
                JSONObject taskMessage = new JSONObject();
                taskMessage.put("job_id", job.getJobId());
                taskMessage.put("operation", job.getOperation());
                taskMessage.put("file_name", job.getFileName());
                taskMessage.put("file_id", job.getFileId());
                taskMessage.put("file_path", filePath);
                taskMessage.put("owner", job.getOwner());
                
                mqttManager.publish("partition/task", taskMessage);
                
                System.out.println("Task sent to File Partition");
            }
            
        } catch (Exception e) {
            System.err.println("Error processing job: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    //Send completion notification to Main container
    private void sendCompletionToMain(String jobId, String status, String details) {
        try {
            JSONObject completion = new JSONObject();
            completion.put("job_id", jobId);
            completion.put("status", status);
            completion.put("details", details);
            
            Job job = activeJobs.get(jobId);
            if (job != null) {
                completion.put("file_id", job.getFileId());
                completion.put("operation", job.getOperation());
            }
            completion.put("timestamp", System.currentTimeMillis());
            
            mqttManager.publish("loadbalancer/complete", completion);
            
            System.out.println("Completion sent to Main container");
            
        } catch (Exception e) {
            System.err.println("Error sending completion: " + e.getMessage());
        }
    }
    
    //Send rejection notification to Main container
    private void sendRejection(int fileId, String operation, String reason) {
        try {
            JSONObject rejection = new JSONObject();
            rejection.put("file_id", fileId);
            rejection.put("operation", operation);
            rejection.put("status", "REJECTED");
            rejection.put("reason", reason);
            rejection.put("timestamp", System.currentTimeMillis());
            
            mqttManager.publish("loadbalancer/complete", rejection);
            
            System.out.println("Rejection sent to Main container");
            
        } catch (Exception e) {
            System.err.println("Error sending rejection: " + e.getMessage());
        }
    }
    
    /**
     * Start status publisher thread
     */
    private void startStatusPublisher() {
        Thread statusThread = new Thread(() -> {
            while (!Thread.currentThread().isInterrupted()) { // Check for interruption
                try {
                    Thread.sleep(5000); // Every 5 seconds

                    // Check if still connected
                    if (!mqttManager.isConnected()) {
                        System.out.println("MQTT disconnected - stopping status publisher");
                        break; // Exit loop if disconnected
                    }

                    // Get queue status
                    Map<String, Integer> status = getQueueStatus();
                    
                    metrics.recordQueueSnapshot(
                    status.get("waiting"),
                    status.get("running"),
                    status.get("completed")
                    );

                    // Publish to Host Manager
                    JSONObject statusMsg = new JSONObject();
                    statusMsg.put("waiting", status.get("waiting"));
                    statusMsg.put("running", status.get("running"));
                    statusMsg.put("completed", status.get("completed"));
                    statusMsg.put("timestamp", System.currentTimeMillis());

                    mqttManager.publish("loadbalancer/queue_status", statusMsg);

                } catch (InterruptedException e) {
                    // Thread interrupted - exit gracefully
                    Thread.currentThread().interrupt();
                    break;
                } catch (Exception e) {
                    // Ignore other errors in status publisher
                }
            }
            System.out.println("Status publisher stopped");
        });

        statusThread.setDaemon(true);
        statusThread.start();
        System.out.println("✓ Status publisher started (every 5s)");
    }

    private void startMetricsPublisher() {
        Thread metricsThread = new Thread(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    Thread.sleep(10_000);
                    if (!mqttManager.isConnected()) {
                        break;
                    }
                    JSONObject report = metrics.getPerformanceReport();
                    mqttManager.publish("loadbalancer/metrics", report);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                } catch (Exception e) {
                    // ignore transient errors
                }
            }
            System.out.println("Metrics publisher stopped");
        });
        metricsThread.setDaemon(true);
        metricsThread.start();
        System.out.println("✓ Metrics publisher started (every 10s)");
    }
    
    //Estimate job duration based on task type
    private int estimateDuration(String taskType) {
        switch (taskType) {
            case "UPLOAD": return 10;
            case "DOWNLOAD": return 5;
            case "DELETE": return 2;
            default: return 5;
        }
    }
    
    //Get current queue status
    public Map<String, Integer> getQueueStatus() {
        String status = loadBalancer.getStatus();
        Map<String, Integer> statusMap = new HashMap<>();
        
        try {
            String[] parts = status.split("\\|");
            int waiting = Integer.parseInt(parts[0].split(":")[1].trim());
            int running = Integer.parseInt(parts[1].split(":")[1].trim());
            int completed = Integer.parseInt(parts[2].split(":")[1].trim());
            
            statusMap.put("waiting", waiting);
            statusMap.put("running", running);
            statusMap.put("completed", completed);
        } catch (Exception e) {
            statusMap.put("waiting", 0);
            statusMap.put("running", 0);
            statusMap.put("completed", 0);
        }
        
        return statusMap;
    }
    
    //Check if accepting tasks
    public boolean isAcceptingTasks() {
        return acceptingTasks;
    }
    
    //Get MQTT connection status 
    public JSONObject getHealthStatus() {
        JSONObject health = new JSONObject();
        health.put("service", "LoadBalancer");
        health.put("mqtt_connected", mqttManager.isConnected());
        health.put("accepting_tasks", acceptingTasks);
        health.put("queue_status", getQueueStatus());
        health.put("timestamp", System.currentTimeMillis());
        return health;
    }
    
    //Shutdown service
    public void shutdown() {
        executorService.shutdown();
        mqttManager.close();
        System.out.println("Load Balancer Service shutdown");
    }
    
}
