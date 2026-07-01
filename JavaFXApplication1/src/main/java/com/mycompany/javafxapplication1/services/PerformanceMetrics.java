/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.javafxapplication1.services;

import org.json.JSONObject;
import org.json.JSONArray;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * @author ntu-user
 */
public class PerformanceMetrics {
    // Counters (thread-safe)
    private AtomicInteger totalFilesProcessed;
    private AtomicInteger successfulOperations;
    private AtomicInteger failedOperations;
    private AtomicLong totalProcessingTime; // milliseconds
    
    // Queue metrics (stored over time)
    private Queue<QueueSnapshot> queueHistory;
    private static final int MAX_HISTORY = 100; // Keep last 100 snapshots
    
    // Operation timings
    private Queue<OperationTiming> recentOperations;
    private static final int MAX_OPERATIONS = 50; // Keep last 50 operations
    
    // System start time
    private long systemStartTime;
    
    public PerformanceMetrics() {
        this.totalFilesProcessed = new AtomicInteger(0);
        this.successfulOperations = new AtomicInteger(0);
        this.failedOperations = new AtomicInteger(0);
        this.totalProcessingTime = new AtomicLong(0);
        this.queueHistory = new ConcurrentLinkedQueue<>();
        this.recentOperations = new ConcurrentLinkedQueue<>();
        this.systemStartTime = System.currentTimeMillis();
        
        System.out.println("Performance Metrics initialized");
    }
    
    /**
     * Record queue snapshot for monitoring
     */
    public void recordQueueSnapshot(int waiting, int running, int completed) {
        QueueSnapshot snapshot = new QueueSnapshot(
            System.currentTimeMillis(),
            waiting,
            running,
            completed
        );
        
        queueHistory.offer(snapshot);
        
        // Maintain max history size
        while (queueHistory.size() > MAX_HISTORY) {
            queueHistory.poll();
        }
    }
    
    /**
     * Record file operation timing
     * @param operation Type of operation 
     * @param fileName Name of file
     * @param fileSize Size in bytes
     * @param duration Time taken in milliseconds
     * @param success Whether operation succeeded
     */
    public void recordOperation(String operation, String fileName, long fileSize, 
                                long duration, boolean success) {
        // Update counters
        totalFilesProcessed.incrementAndGet();
        if (success) {
            successfulOperations.incrementAndGet();
        } else {
            failedOperations.incrementAndGet();
        }
        totalProcessingTime.addAndGet(duration);
        
        // Record operation timing
        OperationTiming timing = new OperationTiming(
            System.currentTimeMillis(),
            operation,
            fileName,
            fileSize,
            duration,
            success
        );
        
        recentOperations.offer(timing);
        
        // Maintain max operations size
        while (recentOperations.size() > MAX_OPERATIONS) {
            recentOperations.poll();
        }
        
        System.out.println("Metrics: " + operation + " - " + fileName + 
                         " (" + duration + "ms) - " + (success ? "SUCCESS" : "FAILED"));
    }
    
    /**
     * Get current throughput (files per second)
     */
    public double getThroughput() {
        long uptime = getUptime();
        if (uptime == 0) return 0.0;
        
        return (totalFilesProcessed.get() * 1000.0) / uptime;
    }
    
    /**
     * Get average processing time (milliseconds)
     */
    public double getAverageProcessingTime() {
        int total = totalFilesProcessed.get();
        if (total == 0) return 0.0;
        
        return (double) totalProcessingTime.get() / total;
    }
    
    /**
     * Get success rate (percentage)
     */
    public double getSuccessRate() {
        int total = totalFilesProcessed.get();
        if (total == 0) return 0.0;
        
        return (successfulOperations.get() * 100.0) / total;
    }
    
    /**
     * Get system uptime in milliseconds
     */
    public long getUptime() {
        return System.currentTimeMillis() - systemStartTime;
    }
    
    /**
     * Get current queue statistics
     */
    public QueueStatistics getQueueStatistics() {
        if (queueHistory.isEmpty()) {
            return new QueueStatistics(0, 0, 0, 0, 0, 0);
        }
        
        int minWaiting = Integer.MAX_VALUE;
        int maxWaiting = 0;
        int totalWaiting = 0;
        int minRunning = Integer.MAX_VALUE;
        int maxRunning = 0;
        int totalRunning = 0;
        int count = 0;
        
        for (QueueSnapshot snapshot : queueHistory) {
            minWaiting = Math.min(minWaiting, snapshot.waiting);
            maxWaiting = Math.max(maxWaiting, snapshot.waiting);
            totalWaiting += snapshot.waiting;
            
            minRunning = Math.min(minRunning, snapshot.running);
            maxRunning = Math.max(maxRunning, snapshot.running);
            totalRunning += snapshot.running;
            
            count++;
        }
        
        double avgWaiting = count > 0 ? (double) totalWaiting / count : 0;
        double avgRunning = count > 0 ? (double) totalRunning / count : 0;
        
        return new QueueStatistics(
            minWaiting == Integer.MAX_VALUE ? 0 : minWaiting,
            maxWaiting,
            avgWaiting,
            minRunning == Integer.MAX_VALUE ? 0 : minRunning,
            maxRunning,
            avgRunning
        );
    }
    
    /**
     * Get performance report as JSON
     */
    public JSONObject getPerformanceReport() {
        JSONObject report = new JSONObject();
        
        // Summary statistics
        report.put("total_files_processed", totalFilesProcessed.get());
        report.put("successful_operations", successfulOperations.get());
        report.put("failed_operations", failedOperations.get());
        report.put("success_rate_percent", String.format("%.2f", getSuccessRate()));
        
        // Performance metrics
        report.put("throughput_files_per_sec", String.format("%.2f", getThroughput()));
        report.put("avg_processing_time_ms", String.format("%.2f", getAverageProcessingTime()));
        report.put("uptime_ms", getUptime());
        report.put("uptime_seconds", getUptime() / 1000);
        
        // Queue statistics
        QueueStatistics queueStats = getQueueStatistics();
        JSONObject queueJson = new JSONObject();
        queueJson.put("waiting_min", queueStats.minWaiting);
        queueJson.put("waiting_max", queueStats.maxWaiting);
        queueJson.put("waiting_avg", String.format("%.2f", queueStats.avgWaiting));
        queueJson.put("running_min", queueStats.minRunning);
        queueJson.put("running_max", queueStats.maxRunning);
        queueJson.put("running_avg", String.format("%.2f", queueStats.avgRunning));
        report.put("queue_statistics", queueJson);
        
        // Recent operations
        JSONArray operations = new JSONArray();
        int count = 0;
        for (OperationTiming op : recentOperations) {
            if (count++ >= 10) break; // Only include last 10
            
            JSONObject opJson = new JSONObject();
            opJson.put("operation", op.operation);
            opJson.put("file_name", op.fileName);
            opJson.put("file_size_bytes", op.fileSize);
            opJson.put("duration_ms", op.duration);
            opJson.put("success", op.success);
            opJson.put("timestamp", op.timestamp);
            operations.put(opJson);
        }
        report.put("recent_operations", operations);
        
        // Timestamp
        report.put("report_timestamp", System.currentTimeMillis());
        
        return report;
    }
    
    /**
     * Get metrics summary
     */
    public String getMetricsSummary() {
        StringBuilder summary = new StringBuilder();
        summary.append("========== PERFORMANCE METRICS ==========\n");
        summary.append(String.format("Total Files Processed: %d\n", totalFilesProcessed.get()));
        summary.append(String.format("Successful: %d | Failed: %d\n", 
            successfulOperations.get(), failedOperations.get()));
        summary.append(String.format("Success Rate: %.2f%%\n", getSuccessRate()));
        summary.append(String.format("Throughput: %.2f files/sec\n", getThroughput()));
        summary.append(String.format("Avg Processing Time: %.2f ms\n", getAverageProcessingTime()));
        summary.append(String.format("Uptime: %d seconds\n", getUptime() / 1000));
        
        QueueStatistics queueStats = getQueueStatistics();
        summary.append("\nQueue Statistics:\n");
        summary.append(String.format("Waiting Queue - Min: %d, Max: %d, Avg: %.2f\n",
            queueStats.minWaiting, queueStats.maxWaiting, queueStats.avgWaiting));
        summary.append(String.format("Running Queue - Min: %d, Max: %d, Avg: %.2f\n",
            queueStats.minRunning, queueStats.maxRunning, queueStats.avgRunning));
        summary.append("=========================================");
        
        return summary.toString();
    }
    
    /**
     * Reset all metrics (for testing)
     */
    public void reset() {
        totalFilesProcessed.set(0);
        successfulOperations.set(0);
        failedOperations.set(0);
        totalProcessingTime.set(0);
        queueHistory.clear();
        recentOperations.clear();
        systemStartTime = System.currentTimeMillis();
        System.out.println("Metrics reset");
    }
    
    // ==================== INNER CLASSES ====================
    
    /**
     * Queue snapshot at a point in time
     */
    public static class QueueSnapshot {
        public final long timestamp;
        public final int waiting;
        public final int running;
        public final int completed;
        
        public QueueSnapshot(long timestamp, int waiting, int running, int completed) {
            this.timestamp = timestamp;
            this.waiting = waiting;
            this.running = running;
            this.completed = completed;
        }
    }
    
    /**
     * Individual operation timing
     */
    public static class OperationTiming {
        public final long timestamp;
        public final String operation;
        public final String fileName;
        public final long fileSize;
        public final long duration;
        public final boolean success;
        
        public OperationTiming(long timestamp, String operation, String fileName,
                              long fileSize, long duration, boolean success) {
            this.timestamp = timestamp;
            this.operation = operation;
            this.fileName = fileName;
            this.fileSize = fileSize;
            this.duration = duration;
            this.success = success;
        }
    }
    
    /**
     * Queue statistics summary
     */
    public static class QueueStatistics {
        public final int minWaiting;
        public final int maxWaiting;
        public final double avgWaiting;
        public final int minRunning;
        public final int maxRunning;
        public final double avgRunning;
        
        public QueueStatistics(int minWaiting, int maxWaiting, double avgWaiting,
                              int minRunning, int maxRunning, double avgRunning) {
            this.minWaiting = minWaiting;
            this.maxWaiting = maxWaiting;
            this.avgWaiting = avgWaiting;
            this.minRunning = minRunning;
            this.maxRunning = maxRunning;
            this.avgRunning = avgRunning;
        }
    }
}
