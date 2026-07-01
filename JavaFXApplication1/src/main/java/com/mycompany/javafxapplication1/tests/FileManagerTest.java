/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.javafxapplication1.tests;

import com.mycompany.javafxapplication1.services.FileManager;
import com.mycompany.javafxapplication1.services.FileManager;
import com.mycompany.javafxapplication1.services.FileManager;
import com.mycompany.javafxapplication1.services.FileManager;

/**
 *
 * @author ntu-user
 */
public class FileManagerTest {
    
    public static void main(String[] args) {
        System.out.println("===== TESTING FILE MANAGER =====");
        
        FileManager fm = new FileManager();
        String testContent = "Hello, COMP20081!";
        
        // Test upload
        boolean uploaded = fm.uploadFile("test.txt", testContent.getBytes(), "ntu-user");
        System.out.println("Upload successful: " + uploaded);
        
        // Test download
        byte[] downloaded = fm.downloadFile("test.txt", "ntu-user");
        if (downloaded != null) {
            System.out.println("Downloaded: " + new String(downloaded));
        }
        
        // Test delete
        boolean deleted = fm.deleteFile("test.txt", "ntu-user");
        System.out.println("Delete successful: " + deleted);
        
        System.out.println("===== TEST COMPLETE =====");
    }
    
}
