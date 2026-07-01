/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.javafxapplication1.models;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.SimpleLongProperty;

/**
 * @author ntu-user
 */
public class FileModel {
    private SimpleStringProperty fileName;
    private SimpleStringProperty filePath;
    private SimpleLongProperty fileSize;
    private SimpleStringProperty owner;
    private SimpleStringProperty permissions; // e.g., "READ,WRITE" or "READ"
    
    public FileModel(String fileName, String filePath, long fileSize, String owner) {
        this.fileName = new SimpleStringProperty(fileName);
        this.filePath = new SimpleStringProperty(filePath);
        this.fileSize = new SimpleLongProperty(fileSize);
        this.owner = new SimpleStringProperty(owner);
        this.permissions = new SimpleStringProperty("READ,WRITE"); // default full access
    }
    
    // Getters and setters for all fields
    public String getFileName() { return fileName.get(); }
    public void setFileName(String name) { this.fileName.set(name); }
    
    public String getFilePath() { return filePath.get(); }
    public void setFilePath(String path) { this.filePath.set(path); }
    
    public long getFileSize() { return fileSize.get(); }
    public void setFileSize(long size) { this.fileSize.set(size); }
    
    public String getOwner() { return owner.get(); }
    public void setOwner(String owner) { this.owner.set(owner); }
    
    public String getPermissions() { return permissions.get(); }
    public void setPermissions(String perms) { this.permissions.set(perms); }
    
}
