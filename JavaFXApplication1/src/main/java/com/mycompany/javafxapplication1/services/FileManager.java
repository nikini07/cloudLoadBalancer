/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.javafxapplication1.services;

import java.io.*;
import java.util.concurrent.locks.ReentrantLock;
import java.nio.file.*;

/**
 * @author ntu-user
 */
public class FileManager {
    private final String baseStoragePath = "/home/ntu-user/file_storage/";
    private final ReentrantLock fileLock = new ReentrantLock();
    
    public FileManager() {
        // Create storage directory if it doesn't exist
        new File(baseStoragePath).mkdirs();
    }
    
    /**
     * Upload a file to local storage
     */
    public boolean uploadFile(String fileName, byte[] fileContent, String owner) {
        fileLock.lock(); // Concurrency control
        try {
            String filePath = baseStoragePath + owner + "/" + fileName;
            new File(filePath).getParentFile().mkdirs();
            
            FileOutputStream fos = new FileOutputStream(filePath);
            fos.write(fileContent);
            fos.close();
            
            System.out.println("File uploaded: " + filePath);
            return true;
            
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        } finally {
            fileLock.unlock();
        }
    }
    
    /**
     * Download a file from storage
     */
    public byte[] downloadFile(String fileName, String owner) {
        fileLock.lock();
        try {
            String filePath = baseStoragePath + owner + "/" + fileName;
            File file = new File(filePath);
            
            if (!file.exists()) {
                System.out.println("File not found: " + filePath);
                return null;
            }
            
            return Files.readAllBytes(file.toPath());
            
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        } finally {
            fileLock.unlock();
        }
    }
    
    /**
     * Delete a file
     */
    public boolean deleteFile(String fileName, String owner) {
        fileLock.lock();
        try {
            String filePath = baseStoragePath + owner + "/" + fileName;
            File file = new File(filePath);
            
            if (file.delete()) {
                System.out.println("Deleted: " + filePath);
                return true;
            }
            return false;
            
        } finally {
            fileLock.unlock();
        }
    }
}