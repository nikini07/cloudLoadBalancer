/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.javafxapplication1;

import java.sql.Timestamp;

/**
 * @author ntu-user
 */
public class FileMetadata {
    private int id;
    private String fileName;
    private long originalSize;
    private int chunkCount;
    private boolean isEncrypted;
    private Timestamp uploadDate;

    public FileMetadata(int id, String fileName, long originalSize, int chunkCount,
                        boolean isEncrypted, Timestamp uploadDate) {
        this.id = id;
        this.fileName = fileName;
        this.originalSize = originalSize;
        this.chunkCount = chunkCount;
        this.isEncrypted = isEncrypted;
        this.uploadDate = uploadDate;
    }

    public int getId() { return id; }
    public String getFileName() { return fileName; }
    public long getOriginalSize() { return originalSize; }
    public int getChunkCount() { return chunkCount; }
    public boolean isEncrypted() { return isEncrypted; }
    public Timestamp getUploadDate() { return uploadDate; }
}

