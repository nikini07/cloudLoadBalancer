/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.javafxapplication1;

import java.sql.Timestamp;

/**
 * @author ntu-user
 */
public class SharedFileInfo {
    private int fileId;
    private String fileName;
    private long fileSize;
    private String ownerName;
    private boolean canRead;
    private boolean canWrite;
    private Timestamp shareDate;

    public SharedFileInfo(int fileId, String fileName, long fileSize, String ownerName,
                          boolean canRead, boolean canWrite, Timestamp shareDate) {
        this.fileId = fileId;
        this.fileName = fileName;
        this.fileSize = fileSize;
        this.ownerName = ownerName;
        this.canRead = canRead;
        this.canWrite = canWrite;
        this.shareDate = shareDate;
    }

    public int getFileId() { return fileId; }
    public String getFileName() { return fileName; }
    public long getFileSize() { return fileSize; }
    public String getOwnerName() { return ownerName; }
    public boolean canRead() { return canRead; }
    public boolean canWrite() { return canWrite; }
    public Timestamp getShareDate() { return shareDate; }
}

