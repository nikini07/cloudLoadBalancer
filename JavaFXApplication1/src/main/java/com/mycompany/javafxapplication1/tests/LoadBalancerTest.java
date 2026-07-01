/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.javafxapplication1.tests;

import com.mycompany.javafxapplication1.models.Job;
import com.mycompany.javafxapplication1.services.LoadBalancer;

/**
 *
 * @author ntu-user
 */
public class LoadBalancerTest {
    
    public static void main(String[] args) {
        System.out.println("===== TESTING LOAD BALANCER =====");
        
        LoadBalancer lb = new LoadBalancer("FCFS");
        
        // Create some test jobs
        Job job1 = new Job("job1", 1, "file1", "UPLOAD", "user1", 5, 0);
        Job job2 = new Job("job2", 2, "file2", "DOWNLOAD", "user2", 3, 0);
        Job job3 = new Job("job3", 3, "file3", "DELETE", "user3", 2, 0);

        
        // Submit jobs
        lb.submitJob(job1);
        lb.submitJob(job2);
        lb.submitJob(job3);
        
        System.out.println("Status: " + lb.getStatus());
        
        // Process jobs
        Job next = lb.selectNextJob();
        System.out.println("Processing: " + next.getJobId());
        lb.completeJob(next);
        
        System.out.println("Status: " + lb.getStatus());
        
        System.out.println("===== TEST COMPLETE =====");
    }
}
