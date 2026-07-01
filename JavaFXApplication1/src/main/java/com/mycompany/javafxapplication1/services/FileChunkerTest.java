/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.javafxapplication1.services;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;

/**
 *
 * @author ntu-user
 */
public class FileChunkerTest {
    
    public static void main(String[] args) {
        System.out.println("===== TESTING FILE CHUNKER =====\n");
        
        try {
            // Create a test file
            String testContent = "Hello COMP20081! ".repeat(100000); // ~1.5MB file
            File testFile = new File("/tmp/test_large.txt");
            FileOutputStream fos = new FileOutputStream(testFile);
            fos.write(testContent.getBytes());
            fos.close();
            
            System.out.println("Created test file: " + testFile.getAbsolutePath());
            System.out.println("File size: " + testFile.length() + " bytes\n");
            
            // Test chunking
            FileChunker chunker = new FileChunker();
            
            System.out.println("--- SPLITTING FILE ---");
            List<FileChunk> chunks = chunker.splitFile(testFile);
            
            System.out.println("\n--- REASSEMBLING FILE ---");
            byte[] reassembled = chunker.reassembleChunks(chunks);
            
            // Verify
            if (reassembled != null) {
                String reassembledContent = new String(reassembled);
                if (reassembledContent.equals(testContent)) {
                    System.out.println("\nSUCCESS! File chunking and reassembly worked perfectly!");
                    System.out.println("Original size: " + testContent.length() + " bytes");
                    System.out.println("Reassembled size: " + reassembled.length + " bytes");
                } else {
                    System.out.println("\nFAILED! Content mismatch after reassembly");
                }
            } else {
                System.out.println("\nFAILED! Reassembly returned null");
            }
            
            // Cleanup
            testFile.delete();
            
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        System.out.println("\n===== TEST COMPLETE =====");
    }
    
}
