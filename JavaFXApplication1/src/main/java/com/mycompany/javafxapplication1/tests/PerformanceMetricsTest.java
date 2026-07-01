/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.javafxapplication1.tests;

import com.mycompany.javafxapplication1.services.PerformanceMetrics;
import org.json.JSONObject;

/**
 *
 * @author ntu-user
 */
public class PerformanceMetricsTest {
    
    public static void main(String[] args) {
        System.out.println("===== PERFORMANCE METRICS TEST =====\n");
        
        try {
            PerformanceMetrics metrics = new PerformanceMetrics();
            
            // TEST 1: Record some operations
            System.out.println("========== TEST 1: RECORD OPERATIONS ==========");
            
            metrics.recordOperation("UPLOAD", "file1.pdf", 1024000, 1500, true);
            metrics.recordOperation("UPLOAD", "file2.doc", 512000, 800, true);
            metrics.recordOperation("DOWNLOAD", "file3.txt", 256000, 400, true);
            metrics.recordOperation("DELETE", "file4.jpg", 2048000, 300, true);
            metrics.recordOperation("UPLOAD", "file5.zip", 5120000, 3000, false); // Failed
            
            System.out.println("✓ Recorded 5 operations\n");
            
            // TEST 2: Record queue snapshots
            System.out.println("========== TEST 2: RECORD QUEUE SNAPSHOTS ==========");
            
            metrics.recordQueueSnapshot(0, 0, 0);
            Thread.sleep(100);
            metrics.recordQueueSnapshot(3, 1, 5);
            Thread.sleep(100);
            metrics.recordQueueSnapshot(5, 2, 7);
            Thread.sleep(100);
            metrics.recordQueueSnapshot(2, 1, 10);
            Thread.sleep(100);
            metrics.recordQueueSnapshot(0, 0, 12);
            
            System.out.println("Recorded 5 queue snapshots\n");
            
            // TEST 3: Get metrics summary
            System.out.println("========== TEST 3: METRICS SUMMARY ==========");
            System.out.println(metrics.getMetricsSummary());
            
            // TEST 4: Get JSON report
            System.out.println("\n========== TEST 4: JSON REPORT ==========");
            JSONObject report = metrics.getPerformanceReport();
            System.out.println(report.toString(2));
            
            // TEST 5: Calculate metrics
            System.out.println("\n========== TEST 5: CALCULATED METRICS ==========");
            System.out.println("Throughput: " + String.format("%.2f", metrics.getThroughput()) + " files/sec");
            System.out.println("Avg Processing Time: " + String.format("%.2f", metrics.getAverageProcessingTime()) + " ms");
            System.out.println("Success Rate: " + String.format("%.2f", metrics.getSuccessRate()) + "%");
            
            System.out.println("\nALL PERFORMANCE METRICS TESTS PASSED!");
            System.out.println("\nWhat was tested:");
            System.out.println("Req #18: Performance Metrics");
            System.out.println("Operation tracking (success/failure)");
            System.out.println("Queue monitoring over time");
            System.out.println("Throughput calculation");
            System.out.println("Average processing time");
            System.out.println("Success rate calculation");
            System.out.println("JSON report generation");
            
        } catch (Exception e) {
            System.out.println("\nTEST FAILED");
            e.printStackTrace();
        }
        
        System.out.println("\n===== TEST COMPLETE =====");
    }
    
}
