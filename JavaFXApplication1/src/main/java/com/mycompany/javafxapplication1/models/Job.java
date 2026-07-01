/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.javafxapplication1.models;

/**
 * @author ntu-user
 */
public class Job {
    private String jobId;
    private int fileId;
    private String fileName;
    private String operation; // upload, download, delete
    private String owner;
    private int duration;
    private long arrivalTime;
    private int artificialDelaySeconds;
    
    public Job(String jobId, int fileId, String fileName, String operation, String owner, int duration, int artificialDelaySeconds) {
        this.jobId = jobId;
        this.fileId = fileId;
        this.fileName = fileName;
        this.operation = operation;
        this.owner = owner;
        this.duration = duration;
        this.artificialDelaySeconds = artificialDelaySeconds;
        this.arrivalTime = System.currentTimeMillis();
    }
    
    public String getJobId() { return jobId; }
    public int getFileId() { return fileId; }
    public String getFileName() { return fileName; }
    public String getOperation() { return operation; }
    public String getOwner() { return owner; }
    public int getDuration() { return duration; }
    public long getArrivalTime() { return arrivalTime; }
    public int getArtificialDelaySeconds() { return artificialDelaySeconds; }

}
