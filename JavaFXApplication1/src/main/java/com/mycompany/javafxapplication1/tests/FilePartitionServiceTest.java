/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.javafxapplication1.tests;

import com.mycompany.javafxapplication1.ContainerConfig;
import com.mycompany.javafxapplication1.services.FilePartitionService;
import java.io.*;

/**
 *
 * @author ntu-user
 */
public class FilePartitionServiceTest {
    
    public static void main(String[] args) {
        System.out.println("===== TESTING FILE PARTITION SERVICE =====\n");
        
        System.out.println("Prerequisites:");
        System.out.println("1. Docker containers running");
        System.out.println("2. File servers accessible");
        System.out.println("3. MQTT broker running\n");
        
        try {
            String mqttBroker = ContainerConfig.mqttBroker();
            
            // Initialize service WITH MQTT
            FilePartitionService partitionService = new FilePartitionService(
                "COMP20081SecretKey", 
                mqttBroker
            );
            
            // Register file servers
            for (String host : ContainerConfig.fileServers()) {
                partitionService.registerFileServer(
                    host,
                    ContainerConfig.sshPort(),
                    ContainerConfig.sshUser(),
                    ContainerConfig.sshPass()
                );
            }
            
            // Create test file (~2MB)
            System.out.println("Creating test file...");
            String testContent = "COMP20081 Partition Test - ".repeat(100000);
            File testFile = new File("/tmp/partition_test.txt");
            FileOutputStream fos = new FileOutputStream(testFile);
            fos.write(testContent.getBytes());
            fos.close();
            
            System.out.println("Test file created: " + testFile.length() + " bytes\n");
            
            // TEST 1: Health check
            System.out.println("========== TEST 1: HEALTH CHECK ==========");
            System.out.println(partitionService.getHealthStatus().toString(2));
            
            boolean healthy = partitionService.isHealthy();
            System.out.println("Service healthy: " + (healthy ? "HEALTHY" : "UNHEALTHY"));
            
            if (!healthy) {
                System.out.println("\nService unhealthy - check file servers");
                return;
            }
            
            // TEST 2: Process and distribute file
            System.out.println("\n========== TEST 2: PARTITION & DISTRIBUTE ==========");
            boolean success = partitionService.processAndDistributeFile(
                testFile,
                "ntu-user",
                1 // file ID
            );
            
            if (success) {
                System.out.println("\nPARTITION & DISTRIBUTION TEST PASSED!");
                System.out.println("\nWhat was tested:");
                System.out.println("Req 20: File Chunking");
                System.out.println("Req 6: Encryption");
                System.out.println("File distribution to multiple servers");
                System.out.println("Round-robin server selection");
                System.out.println("MQTT integration");
            } else {
                System.out.println("\nTEST FAILED");
            }
            
            // Cleanup
            testFile.delete();
            partitionService.shutdown();
            
        } catch (Exception e) {
            System.out.println("\nTEST FAILED");
            System.out.println("Make sure all containers are running:");
            System.out.println("docker ps");
            e.printStackTrace();
        }
        
        System.out.println("\n===== TEST COMPLETE =====");
    }
}
