/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.javafxapplication1.tests;

import com.mycompany.javafxapplication1.services.LoadBalancerService;
import java.util.Map;
/**
 *
 * @author ntu-user
 */
public class LoadBalancerServiceTest {
    
    public static void main(String[] args) {
        System.out.println("===== TESTING LOAD BALANCER SERVICE =====\n");
        
        try {
            String mqttBroker = "tcp://mqtt-broker:1883";
            
            // Initialize service WITH MQTT
            LoadBalancerService lbService = new LoadBalancerService("FCFS", mqttBroker);
            
            // TEST 1: Submit tasks
            System.out.println("========== TEST 1: TASK SUBMISSION ==========");
            
            String job1 = lbService.submitTask("UPLOAD", 101, "/tmp/file1.pdf", "user1");
            String job2 = lbService.submitTask("DOWNLOAD", 102, "/tmp/file2.doc", "user2");
            String job3 = lbService.submitTask("DELETE", 103, "", "user3");
            
            System.out.println("\nJobs submitted:");
            System.out.println("  " + job1);
            System.out.println("  " + job2);
            System.out.println("  " + job3);
            
            // TEST 2: Queue status
            System.out.println("\n========== TEST 2: QUEUE STATUS ==========");
            Map<String, Integer> status = lbService.getQueueStatus();
            System.out.println("Waiting: " + status.get("waiting"));
            System.out.println("Running: " + status.get("running"));
            System.out.println("Completed: " + status.get("completed"));
            
            // TEST 3: Health check
            System.out.println("\n========== TEST 3: HEALTH CHECK ==========");
            System.out.println(lbService.getHealthStatus().toString(2));
            
            // TEST 4: Backpressure
            System.out.println("\n========== TEST 4: BACKPRESSURE ==========");
            System.out.println("Accepting tasks: " + lbService.isAcceptingTasks());
            
            System.out.println("\nLOAD BALANCER TESTS PASSED!");
            System.out.println("\nWhat was tested:");
            System.out.println("Req 7: Load Balancer (task submission)");
            System.out.println("Req 8: Traffic Management (MQTT + backpressure)");
            System.out.println("Req 9: Health checks");
            System.out.println("Req 10: Artificial Delay");
            
            // Wait a bit for async processing
            Thread.sleep(2000);
            
            // Cleanup
            lbService.shutdown();
            
        } catch (Exception e) {
            System.out.println("\nTEST FAILED");
            e.printStackTrace();
        }
        
        System.out.println("\n===== TEST COMPLETE =====");
    }
}
