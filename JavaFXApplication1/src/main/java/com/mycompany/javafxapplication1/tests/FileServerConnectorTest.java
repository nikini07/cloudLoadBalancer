/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.javafxapplication1.tests;

import com.mycompany.javafxapplication1.network.FileServerConnector;
import java.io.File;
import java.io.FileOutputStream;

/**
 *
 * @author ntu-user
 */
public class FileServerConnectorTest {
    
    public static void main(String[] args) {
        System.out.println("===== TESTING FILE SERVER CONNECTOR =====\n");
        
        System.out.println("Make sure your file server containers are running!");
        System.out.println("Run: docker-compose ps\n");
        
        try {
            // Test connection to Files-Server1-Container
            FileServerConnector server1 = new FileServerConnector(
                "Files-Server1-Container",  // hostname from docker-compose
                22,                          // SSH port
                "ntu-user",                 // username
                "ntu-user"                  // password
            );
            
            // Create a test file
            String testContent = "Test file for COMP20081 from JSCH!";
            File testFile = new File("/tmp/jsch_test.txt");
            FileOutputStream fos = new FileOutputStream(testFile);
            fos.write(testContent.getBytes());
            fos.close();
            
            System.out.println("\n--- TESTING FILE TRANSFER ---");
            boolean transferred = server1.transferFile(
                testFile.getAbsolutePath(),
                "/home/ntu-user/jsch_test.txt"
            );
            
            if (transferred) {
                System.out.println("File transfer successful!");
            } else {
                System.out.println("File transfer failed!");
            }
            
            System.out.println("\n--- TESTING FILE RETRIEVAL ---");
            byte[] retrieved = server1.retrieveFile("/home/ntu-user/jsch_test.txt");
            
            if (retrieved != null) {
                String retrievedContent = new String(retrieved);
                if (retrievedContent.equals(testContent)) {
                    System.out.println("File retrieval successful!");
                    System.out.println("Content matches: " + retrievedContent);
                } else {
                    System.out.println("Content mismatch!");
                }
            }
            
            System.out.println("\n--- TESTING HEALTH CHECK ---");
            boolean healthy = server1.isServerHealthy();
            System.out.println("Server health: " + (healthy ? "HEALTHY" : "UNHEALTHY"));
            
            // Cleanup
            testFile.delete();
            
        } catch (Exception e) {
            System.out.println("\nTest failed - Make sure containers are running!");
            e.printStackTrace();
        }
        
        System.out.println("\n===== TEST COMPLETE =====");
    }
    
}
