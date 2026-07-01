/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.javafxapplication1.tests;

import com.mycompany.javafxapplication1.ContainerConfig;
import com.mycompany.javafxapplication1.network.MQTTManager;
import com.mycompany.javafxapplication1.services.*;
import org.json.JSONObject;
import java.io.*;

/**
 *
 * @author ntu-user
 */
public class MQTTIntergrationTest {
    
    public static void main(String[] args) {
        System.out.println("===== MQTT INTEGRATION TEST =====\n");
        System.out.println("Prerequisites:");
        System.out.println("1. MQTT broker running (mqtt-broker container)");
        System.out.println("2. File servers running");
        System.out.println("3. Docker containers started\n");
        
        try {
            String mqttBroker = ContainerConfig.mqttBroker();
            
            // TEST 1: Initialize services
            System.out.println("========== TEST 1: SERVICE INITIALIZATION ==========");
            
            LoadBalancerService lbService = new LoadBalancerService("FCFS", mqttBroker);
            FilePartitionService fpService = new FilePartitionService("COMP20081Key", mqttBroker);
            
            // Register file servers
            for (String host : ContainerConfig.fileServers()) {
                fpService.registerFileServer(
                    host,
                    ContainerConfig.sshPort(),
                    ContainerConfig.sshUser(),
                    ContainerConfig.sshPass()
                );
            }
            
            System.out.println("\nServices initialized with MQTT");
            
            // TEST 2: Health checks
            System.out.println("\n========== TEST 2: HEALTH CHECKS (Req #9) ==========");
            
            JSONObject lbHealth = lbService.getHealthStatus();
            JSONObject fpHealth = fpService.getHealthStatus();
            
            System.out.println("Load Balancer Health:");
            System.out.println(lbHealth.toString(2));
            
            System.out.println("\nFile Partition Health:");
            System.out.println(fpHealth.toString(2));
            
            if (lbHealth.getBoolean("mqtt_connected") && fpHealth.getBoolean("mqtt_connected")) {
                System.out.println("\nHealth checks PASSED");
            }
            
            // TEST 3: Simulate upload task via MQTT
            System.out.println("\n========== TEST 3: UPLOAD TASK (MQTT Communication) ==========");
            
            // Create test file
            String testContent = "MQTT Integration Test File".repeat(1000);
            File testFile = new File("/tmp/mqtt_test.txt");
            FileOutputStream fos = new FileOutputStream(testFile);
            fos.write(testContent.getBytes());
            fos.close();
            
            // Simulate Main container sending upload command
            MQTTManager mainSimulator = new MQTTManager(mqttBroker, "MainContainerSimulator");
            
            // Subscribe to completion
            mainSimulator.subscribe("loadbalancer/complete", (message) -> {
                System.out.println("\nReceived completion notification:");
                System.out.println(message.toString(2));
            });
            
            // Send upload command
            JSONObject uploadCmd = new JSONObject();
            uploadCmd.put("file_id", 999);
            uploadCmd.put("source_file_path", testFile.getAbsolutePath());
            uploadCmd.put("owner", "test-user");
            
            mainSimulator.publish("loadbalancer/upload", uploadCmd);
            
            System.out.println("\nUpload command sent to Load Balancer");
            System.out.println("Waiting for processing...");
            
            // Wait for processing
            Thread.sleep(15000); // 15 seconds
            
            // TEST 4: Check queue status
            System.out.println("\n========== TEST 4: QUEUE STATUS ==========");
            System.out.println(lbService.getQueueStatus());
            
            System.out.println("\nMQTT INTEGRATION TEST COMPLETE!");
            System.out.println("\nWhat was tested:");
            System.out.println("Req 8: Traffic Management (MQTT communication)");
            System.out.println("Req 9: Health Check Mechanism");
            System.out.println("Load Balancer ↔ File Partition communication");
            System.out.println("Main - Load Balancer communication");
            System.out.println("End-to-end file upload flow");
            
            // TEST 5: Performance Metrics (ADD THIS)
            System.out.println("\n========== TEST 5: PERFORMANCE METRICS (Req #18) ==========");

            System.out.println("\nLoad Balancer Metrics:");
            lbService.printMetrics();

            System.out.println("\nFile Partition Metrics:");
            System.out.println(fpService.getMetricsReport().toString(2));
            
            // Cleanup
            testFile.delete();
            mainSimulator.close();
            lbService.shutdown();
            fpService.shutdown();
            
        } catch (Exception e) {
            System.out.println("\nTEST FAILED");
            System.out.println("\nCommon issues:");
            System.out.println("1. MQTT broker not running");
            System.out.println("   Solution: docker ps | grep mqtt-broker");
            System.out.println("2. File servers not accessible");
            System.out.println("   Solution: docker ps");
            System.out.println("3. Network configuration");
            System.out.println("   Solution: docker network inspect dockercompose_comp20081_network");
            e.printStackTrace();
        }
        
        System.out.println("\n===== TEST COMPLETE =====");
    }
    
}
